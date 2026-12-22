package com.banking.customerservice.infraestructura.config;

import java.util.concurrent.Executor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionOperations;
import org.springframework.transaction.support.TransactionTemplate;

@Configuration
public class ConfiguracionAsincronia {

    /** Hilos donde corren los casos de uso; la transacción se abre dentro de cada tarea. */
    @Bean("ejecutorAplicacion")
    public Executor ejecutorAplicacion() {
        var ejecutor = new ThreadPoolTaskExecutor();
        ejecutor.setCorePoolSize(4);
        ejecutor.setMaxPoolSize(16);
        ejecutor.setQueueCapacity(100);
        ejecutor.setThreadNamePrefix("clientes-");
        return ejecutor;
    }

    @Bean
    public TransactionOperations transaccion(PlatformTransactionManager gestor) {
        return new TransactionTemplate(gestor);
    }
}
