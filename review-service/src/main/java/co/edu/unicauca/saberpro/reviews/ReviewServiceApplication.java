package co.edu.unicauca.saberpro.reviews;

import co.edu.unicauca.saberpro.events.rabbit.CommonRabbitConfiguration;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.context.annotation.Import;
import org.springframework.scheduling.annotation.EnableScheduling;

/** svc:revisiones (Corte 3, HU05). Arquitectura hexagonal. */
@SpringBootApplication
@EnableScheduling
@ConfigurationPropertiesScan
@Import(CommonRabbitConfiguration.class)
public class ReviewServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(ReviewServiceApplication.class, args);
    }
}
