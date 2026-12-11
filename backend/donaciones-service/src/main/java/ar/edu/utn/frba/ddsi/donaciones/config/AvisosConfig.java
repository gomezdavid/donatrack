package ar.edu.utn.frba.ddsi.donaciones.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

@Configuration
public class AvisosConfig {

    // avisos a notificaciones e incentivos de los donantes importados por csv.
    // pool fijo de 4 para no saturar a los otros servicios, el resto espera en la cola (sin limite)
    @Bean
    public ThreadPoolTaskExecutor avisosImportacionExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(4);
        executor.setMaxPoolSize(4);
        executor.setQueueCapacity(Integer.MAX_VALUE);
        executor.setThreadNamePrefix("avisos-importacion-");
        // si se apaga el servicio espera un rato a que salgan los avisos pendientes
        executor.setWaitForTasksToCompleteOnShutdown(true);
        executor.setAwaitTerminationSeconds(30);
        return executor;
    }
}
