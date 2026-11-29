    package com.ecommerce.project.exception;

    import com.ecommerce.project.dto.APIResponse;
    import org.springframework.boot.context.config.ConfigDataResourceNotFoundException;
    import org.springframework.http.HttpStatus;
    import org.springframework.http.ResponseEntity;
    import org.springframework.validation.FieldError;
    import org.springframework.web.bind.MethodArgumentNotValidException;
    import org.springframework.web.bind.annotation.ExceptionHandler;
    import org.springframework.web.bind.annotation.RestControllerAdvice;

    import java.util.HashMap;
    import java.util.Map;

    @RestControllerAdvice
    public class GlobalExceptionHandler {

        @ExceptionHandler(MethodArgumentNotValidException.class)
        public ResponseEntity<Map<String, String>> MethodArgumentNotValidExceptionHandler(MethodArgumentNotValidException e) {
            Map<String, String> response = new HashMap<>();
            e.getBindingResult().getAllErrors().forEach((error) -> {
                String fieldName = ((FieldError)error).getField();
                String errorMessage = error.getDefaultMessage();
                response.put(fieldName, errorMessage);
            });
            return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
        }

        @ExceptionHandler(ResourceNotFoundException.class)
        public ResponseEntity<APIResponse> ResourceNotFoundExceptionHandler(ResourceNotFoundException e) {
            String message =  e.getMessage();
            APIResponse apiResponse = new APIResponse(message, false);
            return new ResponseEntity<APIResponse>(apiResponse, HttpStatus.NOT_FOUND);
        }

        @ExceptionHandler(APIException.class)
        public ResponseEntity<APIResponse> APIExceptionHandler(APIException e) {
            String message =  e.getMessage();
            APIResponse apiResponse = new APIResponse(message, false);
            return new ResponseEntity<APIResponse>(apiResponse, HttpStatus.BAD_REQUEST);
        }

        @ExceptionHandler(com.stripe.exception.StripeException.class)
        public ResponseEntity<APIResponse> StripeExceptionHandler(com.stripe.exception.StripeException e) {
            APIResponse apiResponse = new APIResponse("Stripe error: " + e.getUserMessage(), false);
            return new ResponseEntity<APIResponse>(apiResponse, HttpStatus.BAD_GATEWAY);
        }

        @ExceptionHandler(InvalidRefreshTokenException.class)
        public ResponseEntity<APIResponse> InvalidRefreshTokenExceptionHandler (InvalidRefreshTokenException e) {
            String message = e.getMessage();
            APIResponse apiResponse = new APIResponse(message, false);
            return new ResponseEntity<APIResponse>(apiResponse, HttpStatus.BAD_REQUEST);
        }

    }
