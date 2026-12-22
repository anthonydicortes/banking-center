package com.banking.pruebas;

import com.intuit.karate.Results;
import com.intuit.karate.Runner;
import static org.junit.jupiter.api.Assertions.assertEquals;
import org.junit.jupiter.api.Test;

/** Ejecuta todos los escenarios Karate del módulo; el reporte HTML queda en build/karate-reports. */
class EjecutorKarate {

    @Test
    void ejecutarEscenarios() {
        Results resultados = Runner.path("classpath:karate")
                .outputCucumberJson(false)
                .reportDir("build/karate-reports")
                .parallel(1);
        assertEquals(0, resultados.getFailCount(), resultados.getErrorMessages());
    }
}
