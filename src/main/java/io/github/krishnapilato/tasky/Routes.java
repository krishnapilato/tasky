package io.github.krishnapilato.tasky;

import module java.base;
import io.javalin.config.JavalinConfig;
import io.javalin.http.HttpResponseException;
import io.javalin.http.HttpStatus;
import io.javalin.http.staticfiles.Location;
import io.javalin.json.JavalinJackson3;
import org.eclipse.jetty.http.HttpCookie;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import tools.jackson.core.JacksonException;

public final class Routes {

    private static final Logger LOG = LoggerFactory.getLogger(Routes.class);

    private Routes() { }

    public static void configure(JavalinConfig config) {
        config.startup.showJavalinBanner = false;
        config.concurrency.useVirtualThreads = true;
        config.http.maxRequestSize = 16_384;
        config.jsonMapper(new JavalinJackson3(ApplicationJson.MAPPER, false));
        config.staticFiles.add(files -> {
            files.hostedPath = "/";
            files.directory = "/web";
            files.location = Location.CLASSPATH;
            files.headers = Map.of("Cache-Control", "no-cache");
        });
        config.jetty.modifyServletContextHandler(context -> context.getSessionHandler().setSameSite(HttpCookie.SameSite.STRICT));
        config.requestLogger.http((context, millis) -> {
            if (context.path().startsWith("/api/")) LOG.info("{} {} {} in {} ms", context.method(), context.path(), context.statusCode(), Math.round(millis));
        });

        var security = new ApiSecurity();
        config.routes.before(security::secure);
        config.routes.exception(HttpResponseException.class, (failure, context) -> context.status(failure.getStatus()).json(Map.of("message", failure.getMessage())));
        config.routes.exception(JacksonException.class, (_, context) -> context.status(HttpStatus.BAD_REQUEST).json(Map.of("message", "The request could not be read")));
        config.routes.exception(Exception.class, (failure, context) -> {
            LOG.error("{} {} failed", context.method(), context.path(), failure);
            context.status(HttpStatus.INTERNAL_SERVER_ERROR).json(Map.of("message", "Something went wrong on the server"));
        });
        var accounts = new AccountController();
        var tasks = new TaskController();
        config.routes.get("/api/account", accounts::account);
        config.routes.post("/api/account/login", accounts::login);
        config.routes.post("/api/account/logout", accounts::signOut);
        config.routes.get("/api/tasks", tasks::list);
        config.routes.post("/api/tasks", tasks::create);
        config.routes.put("/api/tasks/{id}", tasks::update);
        config.routes.delete("/api/tasks/{id}", tasks::delete);
    }
}
