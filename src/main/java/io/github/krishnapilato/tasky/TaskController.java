package io.github.krishnapilato.tasky;

import module java.base;
import io.github.krishnapilato.tasky.model.Task;
import io.javalin.http.Context;
import io.javalin.http.HttpStatus;
import io.javalin.http.UnauthorizedResponse;

final class TaskController {

    private final TaskService tasks = new TaskService();

    void list(Context context) {
        context.json(tasks.list(userId(context)));
    }

    void create(Context context) {
        context.status(HttpStatus.CREATED).json(tasks.create(userId(context), body(context), context.header("X-Time-Zone")));
    }

    void update(Context context) {
        context.json(tasks.update(userId(context), context.pathParam("id"), body(context), context.header("X-Time-Zone")));
    }

    void delete(Context context) {
        tasks.delete(userId(context), context.pathParam("id"));
        context.status(HttpStatus.NO_CONTENT);
    }

    private static long userId(Context context) {
        return AccountController.signedIn(context).orElseThrow(() -> new UnauthorizedResponse("Sign in to continue"));
    }

    private static Task body(Context context) {
        return Optional.ofNullable(ApplicationJson.MAPPER.readValue(context.body(), Task.class))
                .orElseThrow(() -> new io.javalin.http.BadRequestResponse("The request could not be read"));
    }
}
