package dev.jobdigest;

import dev.jobdigest.application.JobDigestApplication;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Main {
    private static final Logger LOGGER = LoggerFactory.getLogger(Main.class);

    public static void main(String[] args) {
        try {
            new JobDigestApplication().run();
        } catch (Exception exception) {
            LOGGER.error("Job digest failed ({})", exception.getClass().getSimpleName());
            System.exit(1);
        }
    }
}