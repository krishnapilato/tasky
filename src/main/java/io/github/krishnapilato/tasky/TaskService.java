package io.github.krishnapilato.tasky;

import module java.base;
import io.github.krishnapilato.tasky.model.Task;
import io.javalin.http.BadRequestResponse;
import io.javalin.http.NotFoundResponse;
import io.javalin.http.UnprocessableContentResponse;

final class TaskService {

    private static final Pattern TASK_ID = Pattern.compile("\\d{1,18}");
    private static final ZoneId DEFAULT_ZONE = ZoneId.of("Europe/Rome");

    List<Task> list(long owner) {
        return Store.tasks(owner);
    }

    Task create(long owner, Task task, String timeZone) {
        return Store.addTask(owner, checked(task, null, today(timeZone)));
    }

    Task update(long owner, String rawId, Task task, String timeZone) {
        var id = taskId(rawId);
        var current = Store.task(owner, id).orElseThrow(TaskService::missing);
        return Store.updateTask(owner, id, checked(task, current.due(), today(timeZone))).orElseThrow(TaskService::missing);
    }

    void delete(long owner, String rawId) {
        if (!Store.deleteTask(owner, taskId(rawId))) throw missing();
    }

    private static Task checked(Task task, LocalDate currentDue, LocalDate today) {
        if (task.due() != null && (task.due().getYear() < 1 || task.due().getYear() > 9999)) throw unreadable();
        if (task.title().isEmpty()) throw new UnprocessableContentResponse("Give the task a title.");
        if (task.title().length() > 50) throw new UnprocessableContentResponse("Keep the title under 50 characters.");
        if (task.notes().length() > 150) throw new UnprocessableContentResponse("Keep the notes under 150 characters.");
        if (task.due() != null && !task.due().equals(currentDue) && task.due().isBefore(today)) throw new UnprocessableContentResponse("Pick today or a later date.");
        return task;
    }

    private static LocalDate today(String timeZone) {
        try {
            return LocalDate.now(Optional.ofNullable(timeZone).map(ZoneId::of).orElse(DEFAULT_ZONE));
        } catch (DateTimeException _) {
            throw unreadable();
        }
    }

    private static long taskId(String value) {
        if (!TASK_ID.matcher(value).matches()) throw missing();
        return Long.parseLong(value);
    }

    private static BadRequestResponse unreadable() {
        return new BadRequestResponse("The request could not be read");
    }

    private static NotFoundResponse missing() {
        return new NotFoundResponse("Task not found");
    }
}
