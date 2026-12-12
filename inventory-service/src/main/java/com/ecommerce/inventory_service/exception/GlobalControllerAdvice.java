package com.ecommerce.inventory_service.exception;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;

import java.net.URI;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

@Slf4j
@RestControllerAdvice
public class GlobalControllerAdvice {

	@ExceptionHandler(ResourceNotFoundException.class)
	public ProblemDetail handleResourceNotFoundException(ResourceNotFoundException ex, WebRequest request) {
		log.warn("Recurso no encontrado - Path: {}, Message: {}",
                request.getDescription(false), ex.getMessage());
		
		ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
		problem.setTitle("Recurso no encontrado");
		problem.setType(URI.create("https://api.ecommerce.com/errors/not-found"));
		problem.setProperty("Timestamp", Instant.now());

		problem.setProperty("Resource", ex.getResourceName());
		problem.setProperty("Field", ex.getFieldValue());
		problem.setProperty("Value", ex.getFieldValue());

		return problem;
	}

	@ExceptionHandler(MethodArgumentNotValidException.class)
	public ProblemDetail handleMethodArgumentNotValidException(MethodArgumentNotValidException ex) {
		ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST,
				"La validación falló en uno o mas campos");
		problem.setTitle("Error de Validacion");
		problem.setType(URI.create("https://api.ecommerce.com/errors/error-validation"));
		problem.setProperty("Timestamp", Instant.now());

		Map<String, String> errorMap = new HashMap<>();

		ex.getBindingResult().getFieldErrors().forEach(error -> {
			errorMap.put(error.getField(), error.getDefaultMessage());
		});

		problem.setProperty("errors", errorMap);

		return problem;
	}
	
	@ExceptionHandler(Exception.class)
    public ProblemDetail handleException(Exception ex, WebRequest request){
		log.error("A ocurrido un error inesperado {}:  {}",
                request.getDescription(false), ex.getMessage(), ex);
		
		ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.INTERNAL_SERVER_ERROR,
                "A ocurrido un error inesperado. Por favor, contactar con el administrador"
        );
		
		problem.setTitle("Internal Server Error");
        problem.setType(URI.create("https://api.ecommerce.com/errors/internal"));
        problem.setProperty("Timestamp", Instant.now());
		
		return problem;
	}
}
