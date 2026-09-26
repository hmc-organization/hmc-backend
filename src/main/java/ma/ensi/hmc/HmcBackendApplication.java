package ma.ensi.hmc;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class HmcBackendApplication {

    public static void main(String[] args) {
        SpringApplication.run(HmcBackendApplication.class, args);
    }

}