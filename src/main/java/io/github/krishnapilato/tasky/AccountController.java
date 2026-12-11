package io.github.krishnapilato.tasky;

import module java.base;
import io.github.krishnapilato.tasky.model.User;
import io.javalin.http.Context;
import io.javalin.http.HttpStatus;
import jakarta.servlet.http.HttpSession;

final class AccountController {

    private static final String USER_ID = "userId";

    record Form(String email, String password) { }
    record Account(boolean demo, User.View user) { }

    private final AccountService accounts = new AccountService();

    static Optional<Long> signedIn(Context context) {
        return Optional.ofNullable(context.req().getSession(false)).map(session -> (Long) session.getAttribute(USER_ID));
    }

    void account(Context context) {
        var user = signedIn(context).flatMap(Store::user).map(User::view).orElse(null);
        context.json(new Account(false, user));
    }

    private void signIn(Context context, User user) {
        context.req().getSession(true);
        context.req().changeSessionId();
        context.req().getSession().setAttribute(USER_ID, user.id());
        context.req().getSession().setMaxInactiveInterval(1800);
        context.json(user.view());
    }

    void signOut(Context context) {
        Optional.ofNullable(context.req().getSession(false)).ifPresent(HttpSession::invalidate);
        context.status(HttpStatus.NO_CONTENT);
    }

    void login(Context context) {
        signIn(context, accounts.login(body(context)));
    }

    private static Form body(Context context) {
        return Optional.ofNullable(ApplicationJson.MAPPER.readValue(context.body(), Form.class))
                .orElseThrow(() -> new io.javalin.http.BadRequestResponse("The request could not be read"));
    }
}
