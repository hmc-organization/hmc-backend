package ma.ensi.hmc.core.exception;

import ma.ensi.hmc.core.dto.api.SuccessResponse;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.sql.SQLException;
import java.time.LocalDateTime;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler({SQLException.class, DataAccessException.class})
    public ResponseEntity<SuccessResponse<Void>> handleDatabaseErrors(Exception ex) {
        SuccessResponse<Void> response = SuccessResponse.<Void>builder()
                .status(HttpStatus.INTERNAL_SERVER_ERROR.value())
                .title("Database Error")
                .message("Une erreur s'est produite au niveau de la base de données. Veuillez contacter l'administrateur.")
                .timestamp(LocalDateTime.now())
                .build();
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
    }

    @ExceptionHandler(BadCredentialsException.class)
    public ResponseEntity<SuccessResponse<Void>> handleBadCredentials(BadCredentialsException ex) {
        SuccessResponse<Void> response = SuccessResponse.<Void>builder()
                .status(HttpStatus.UNAUTHORIZED.value())
                .title("Authentication Failed")
                .message("Email ou mot de passe incorrect.")
                .timestamp(LocalDateTime.now())
                .build();
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
    }

    @ExceptionHandler(RuntimeException.class)
    public ResponseEntity<SuccessResponse<Void>> handleRuntimeException(RuntimeException ex) {
        SuccessResponse<Void> response = SuccessResponse.<Void>builder()
                .status(HttpStatus.BAD_REQUEST.value())
                .title("Validation Error")
                .message(ex.getMessage())
                .timestamp(LocalDateTime.now())
                .build();
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<SuccessResponse<Void>> handleGenericErrors(Exception ex) {
        SuccessResponse<Void> response = SuccessResponse.<Void>builder()
                .status(HttpStatus.INTERNAL_SERVER_ERROR.value())
                .title("Server Error")
                .message("Une erreur inattendue s'est produite.")
                .timestamp(LocalDateTime.now())
                .build();
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
    }
}