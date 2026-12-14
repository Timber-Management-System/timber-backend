package lk.timbertrack;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/** TimberTrack backend. Start it with ./mvnw spring-boot:run (see docs/01-getting-started.md). */
@SpringBootApplication
@ConfigurationPropertiesScan
public class TimberTrackApplication {

    public static void main(String[] args) {
        SpringApplication.run(TimberTrackApplication.class, args);
    }
}
