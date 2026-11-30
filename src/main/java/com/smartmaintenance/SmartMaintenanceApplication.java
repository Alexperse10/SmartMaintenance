package com.smartmaintenance;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Punto de entrada de la aplicación.
 * Spring Boot busca los componentes (@Controller, @Service, @Repository...) en este paquete y sus subpaquetes.
 */
@SpringBootApplication
public class SmartMaintenanceApplication {

    public static void main(String[] args) {
        SpringApplication.run(SmartMaintenanceApplication.class, args);
    }
}
