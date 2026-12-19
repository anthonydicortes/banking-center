package com.banking.customerservice.infraestructura.excepciones;

import com.banking.customerservice.dominio.excepciones.ClienteDuplicadoException;
import com.banking.customerservice.dominio.excepciones.ClienteNoEncontradoException;
import com.banking.customerservice.infraestructura.web.ErrorRespuesta;
import jakarta.servlet.http.HttpServletRequest;
import java.time.LocalDateTime;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Único lugar de este microservicio que traduce excepciones a respuestas HTTP. */
@RestControllerAdvice
public class ManejadorExcepciones {

    private static final Logger LOG = LoggerFactory.getLogger(ManejadorExcepciones.class);

    @ExceptionHandler(ClienteNoEncontradoException.class)
    public ResponseEntity<ErrorRespuesta> noEncontrado(ClienteNoEncontradoException e, HttpServletRequest solicitud) {
        return respuesta(HttpStatus.NOT_FOUND, "No encontrado", e.getMessage(), solicitud);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorRespuesta> parametroInvalido(MethodArgumentTypeMismatchException e,
                                                            HttpServletRequest solicitud) {
        return respuesta(HttpStatus.BAD_REQUEST, "Solicitud inválida",
                "El parámetro '" + e.getName() + "' tiene un valor inválido", solicitud);
    }

    @ExceptionHandler(ClienteDuplicadoException.class)
    public ResponseEntity<ErrorRespuesta> duplicado(ClienteDuplicadoException e, HttpServletRequest solicitud) {
        return respuesta(HttpStatus.CONFLICT, "Conflicto", e.getMessage(), solicitud);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorRespuesta> validacion(MethodArgumentNotValidException e,
                                                     HttpServletRequest solicitud) {
        var mensaje = e.getBindingResult().getFieldErrors().stream()
                .map(error -> error.getField() + ": " + error.getDefaultMessage())
                .sorted()
                .collect(Collectors.joining("; "));
        return respuesta(HttpStatus.BAD_REQUEST, "Solicitud inválida", mensaje, solicitud);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorRespuesta> cuerpoIlegible(HttpMessageNotReadableException e,
                                                         HttpServletRequest solicitud) {
        return respuesta(HttpStatus.BAD_REQUEST, "Solicitud inválida",
                "El cuerpo de la solicitud es inválido", solicitud);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorRespuesta> inesperada(Exception e, HttpServletRequest solicitud) {
        LOG.error("Error inesperado en {}", solicitud.getRequestURI(), e);
        return respuesta(HttpStatus.INTERNAL_SERVER_ERROR, "Error interno", "Error interno del servidor", solicitud);
    }

    static ResponseEntity<ErrorRespuesta> respuesta(HttpStatus estado, String error, String mensaje,
                                                          HttpServletRequest solicitud) {
        var cuerpo = new ErrorRespuesta(LocalDateTime.now(), estado.value(), error, mensaje,
                solicitud.getRequestURI());
        return ResponseEntity.status(estado).body(cuerpo);
    }
}
