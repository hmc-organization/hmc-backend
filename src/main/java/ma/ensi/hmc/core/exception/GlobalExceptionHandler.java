package ma.ensi.hmc.core.exception;

import ma.ensi.hmc.core.dto.api.SuccessResponse;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.bind.MethodArgumentNotValidException;
import java.util.stream.Collectors;

import java.sql.SQLException;
import java.time.LocalDateTime;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler({SQLException.class, DataAccessException.class, DataIntegrityViolationException.class})
    public ResponseEntity<SuccessResponse<Void>> handleDatabaseErrors(Exception ex) {
        SuccessResponse<Void> response = SuccessResponse.<Void>builder()
                .status(HttpStatus.INTERNAL_SERVER_ERROR.value())
                .title("Database Error")
                .message("A database error occurred. Please try again.")
                .timestamp(LocalDateTime.now())
                .build();
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
    }

    @ExceptionHandler(BadCredentialsException.class)
    public ResponseEntity<SuccessResponse<Void>> handleBadCredentials(BadCredentialsException ex) {
        SuccessResponse<Void> response = SuccessResponse.<Void>builder()
                .status(HttpStatus.UNAUTHORIZED.value())
                .title("Authentication Failed")
                .message("Incorrect email or password.")
                .timestamp(LocalDateTime.now())
                .build();
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
    }

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<SuccessResponse<Void>> handleResourceNotFound(ResourceNotFoundException ex) {
        SuccessResponse<Void> response = SuccessResponse.<Void>builder()
                .status(HttpStatus.NOT_FOUND.value())
                .title("Not Found")
                .message(ex.getMessage())
                .timestamp(LocalDateTime.now())
                .build();
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
    }

    @ExceptionHandler(ConflictException.class)
    public ResponseEntity<SuccessResponse<Void>> handleConflict(ConflictException ex) {
        SuccessResponse<Void> response = SuccessResponse.<Void>builder()
                .status(HttpStatus.CONFLICT.value())
                .title("Conflict")
                .message(ex.getMessage())
                .timestamp(LocalDateTime.now())
                .build();
        return ResponseEntity.status(HttpStatus.CONFLICT).body(response);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<SuccessResponse<Void>> handleIllegalArgument(IllegalArgumentException ex) {
        SuccessResponse<Void> response = SuccessResponse.<Void>builder()
                .status(HttpStatus.BAD_REQUEST.value())
                .title("Invalid Request")
                .message(ex.getMessage() != null ? ex.getMessage() : "Invalid argument provided.")
                .timestamp(LocalDateTime.now())
                .build();
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
    }

    @ExceptionHandler(RuntimeException.class)
    public ResponseEntity<SuccessResponse<Void>> handleRuntimeException(RuntimeException ex) {
        SuccessResponse<Void> response = SuccessResponse.<Void>builder()
                .status(HttpStatus.BAD_REQUEST.value())
                .title("Validation Error")
                .message(ex.getMessage() != null ? ex.getMessage() : "An unexpected error occurred")
                .timestamp(LocalDateTime.now())
                .build();
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<SuccessResponse<Void>> handleGenericErrors(Exception ex) {
        SuccessResponse<Void> response = SuccessResponse.<Void>builder()
                .status(HttpStatus.INTERNAL_SERVER_ERROR.value())
                .title("Server Error")
                .message("An unexpected error occurred. Please try again later.")
                .timestamp(LocalDateTime.now())
                .build();
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
    }

    @ExceptionHandler(org.springframework.security.access.AccessDeniedException.class)
    public ResponseEntity<SuccessResponse<Void>> handleAccessDenied(org.springframework.security.access.AccessDeniedException ex) {
        SuccessResponse<Void> response = SuccessResponse.<Void>builder()
                .status(HttpStatus.FORBIDDEN.value())
                .title("Access Denied")
                .message("You do not have permission to access this resource.")
                .timestamp(LocalDateTime.now())
                .build();
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(response);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<SuccessResponse<Void>> handleValidationExceptions(MethodArgumentNotValidException ex) {
        String errorMessage = ex.getBindingResult().getFieldErrors().stream()
                .map(error -> error.getField() + ": " + error.getDefaultMessage())
                .collect(Collectors.joining(", "));

        SuccessResponse<Void> response = SuccessResponse.<Void>builder()
                .status(HttpStatus.BAD_REQUEST.value())
                .title("Validation Error")
                .message(errorMessage) 
                .timestamp(LocalDateTime.now())
                .build();
        
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
    }

    @ExceptionHandler(org.springframework.web.servlet.resource.NoResourceFoundException.class)
    public ResponseEntity<SuccessResponse<Void>> handleNoResourceFound(org.springframework.web.servlet.resource.NoResourceFoundException ex) {
        SuccessResponse<Void> response = SuccessResponse.<Void>builder()
                .status(HttpStatus.NOT_FOUND.value())
                .title("Endpoint Not Found")
                .message("The requested URL was not found on this server.")
                .timestamp(LocalDateTime.now())
                .build();
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
    }
}