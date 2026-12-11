package io.github.krishnapilato.tasky;

import io.javalin.Javalin;
import org.slf4j.LoggerFactory;

import java.io.IOException;

public final class Tasky {

    void main() throws IOException {
        Seed.load();
        Javalin.create(Routes::configure).start(8080);
        LoggerFactory.getLogger(Tasky.class).info("Tasky is running at http://localhost:8080");
    }
}
