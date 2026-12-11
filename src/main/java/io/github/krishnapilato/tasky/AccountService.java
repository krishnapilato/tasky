package io.github.krishnapilato.tasky;

import module java.base;
import com.password4j.Password;
import io.github.krishnapilato.tasky.model.User;
import io.javalin.http.TooManyRequestsResponse;
import io.javalin.http.UnauthorizedResponse;

final class AccountService {

    private static final Pattern EMAIL = Pattern.compile("[^@\\s]+@[^@\\s.]++(?:\\.[^@\\s.]++)++");
    private static final int MAX_FAILED_LOGINS = 8;
    private static final Duration LOGIN_WINDOW = Duration.ofMinutes(10);
    private static final String WRONG_LOGIN = "Email or password is incorrect.";
    private static final Map<String, List<Instant>> FAILED_LOGINS = new ConcurrentHashMap<>();
    private static final String UNKNOWN_USER_HASH = hash(UUID.randomUUID().toString());

    User login(AccountController.Form form) {
        var email = text(form.email()).toLowerCase(Locale.ROOT);
        var password = form.password();
        if (email.length() > 254 || !EMAIL.matcher(email).matches() || password == null || password.length() > 1024) throw new UnauthorizedResponse(WRONG_LOGIN);
        var since = Instant.now().minus(LOGIN_WINDOW);
        FAILED_LOGINS.entrySet().removeIf(entry -> entry.getValue().stream().noneMatch(since::isBefore));
        if (FAILED_LOGINS.getOrDefault(email, List.of()).stream().filter(since::isBefore).count() >= MAX_FAILED_LOGINS) throw new TooManyRequestsResponse("Too many attempts. Try again in a few minutes");
        var user = Store.userByEmail(email);
        var valid = Password.check(password, user.map(User::passwordHash).orElse(UNKNOWN_USER_HASH)).withArgon2();
        var match = user.filter(_ -> valid);
        if (match.isPresent()) FAILED_LOGINS.remove(email);
        else FAILED_LOGINS.merge(email, List.of(Instant.now()), (old, added) -> Stream.concat(old.stream().filter(since::isBefore), added.stream()).toList());
        return match.orElseThrow(() -> new UnauthorizedResponse(WRONG_LOGIN));
    }

    static String hash(String password) {
        return Password.hash(password).addRandomSalt().withArgon2().getResult();
    }

    private static String text(String value) {
        return value == null ? "" : value.strip();
    }
}
