package com.bulteslim.common;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

import com.bulteslim.exception.ClaimNotFoundException;
import com.bulteslim.exception.DuplicateClaimException;
import com.bulteslim.exception.EmailAlreadyExistsException;
import com.bulteslim.exception.InvalidClaimStateException;
import com.bulteslim.exception.InvalidCredentialsException;
import com.bulteslim.exception.InvalidCurrentPasswordException;
import com.bulteslim.exception.InvalidItemException;
import com.bulteslim.exception.InvalidItemStateException;
import com.bulteslim.exception.ItemNotFoundException;
import com.bulteslim.exception.ItemPhotoNotFoundException;
import com.bulteslim.exception.StaleItemVersionException;
import com.bulteslim.exception.StaleUserVersionException;
import com.bulteslim.exception.UserNotFoundException;
import com.bulteslim.storage.FileStorageException;
import com.bulteslim.storage.InvalidPhotoException;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
@RestControllerAdvice
public class GlobalExceptionHandler {

        @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiErrorResponse> handleValidation(
            MethodArgumentNotValidException exception,
            HttpServletRequest request
    ) {

        Map<String, String> fieldErrors = new LinkedHashMap<>();

        exception.getBindingResult()
                .getFieldErrors()
                .forEach(error -> {

                    String field = error.getField();

                    if ("passwordValid".equals(field)) {
                        field = "password";
                    }

                    if ("newPasswordValid".equals(field)
                            || "passwordDifferent".equals(field)) {
                        field = "newPassword";
                    }
                    if ("roleAllowed".equals(field)) {
                        field = "role";
                    }
                    if ("dateRangeValid".equals(field)) {
                        field = "endDate";
                    }

                    fieldErrors.putIfAbsent(
                            field,
                            error.getDefaultMessage()
                    );
                });

        return buildResponse(
                HttpStatus.BAD_REQUEST,
                "VALIDATION_ERROR",
                "Girilen bilgiler geçersiz.",
                request,
                fieldErrors
        );
    }

    @ExceptionHandler(EmailAlreadyExistsException.class)
    public ResponseEntity<ApiErrorResponse> handleDuplicateEmail(
            HttpServletRequest request
    ) {

        return buildResponse(
                HttpStatus.CONFLICT,
                "EMAIL_ALREADY_EXISTS",
                "Bu e-posta adresi zaten kayıtlı.",
                request,
                Map.of()
        );
    }
   @ExceptionHandler(InvalidCredentialsException.class)
    public ResponseEntity<ApiErrorResponse> handleInvalidCredentials(
            HttpServletRequest request
    ) {

        return buildResponse(
                HttpStatus.UNAUTHORIZED,
                "INVALID_CREDENTIALS",
                "E-posta adresi veya parola hatalı.",
                request,
                Map.of()
        );
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiErrorResponse> handleInvalidJson(
            HttpServletRequest request
    ) {

        return buildResponse(
                HttpStatus.BAD_REQUEST,
                "INVALID_JSON",
                "İstek gövdesi geçersiz veya eksik.",
                request,
                Map.of()
        );
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ApiErrorResponse> handleConstraintViolation(
            HttpServletRequest request
    ) {

        return buildResponse(
                HttpStatus.BAD_REQUEST,
                "VALIDATION_ERROR",
                "Girilen bilgiler doğrulama kurallarına uymuyor.",
                request,
                Map.of()
        );
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<ApiErrorResponse> handleUnsupportedMediaType(
            HttpServletRequest request
    ) {

        return buildResponse(
                HttpStatus.UNSUPPORTED_MEDIA_TYPE,
                "UNSUPPORTED_MEDIA_TYPE",
                "Desteklenmeyen içerik türü.",
                request,
                Map.of()
        );
    }
        @ExceptionHandler(InvalidCurrentPasswordException.class)
    public ResponseEntity<ApiErrorResponse> handleInvalidPassword(
            HttpServletRequest request
    ) {

        return buildResponse(
                HttpStatus.BAD_REQUEST,
                "INVALID_CURRENT_PASSWORD",
                "Mevcut parola hatalı.",
                request,
                Map.of()
        );
    }

    @ExceptionHandler(UserNotFoundException.class)
    public ResponseEntity<ApiErrorResponse> handleUserNotFound(
            HttpServletRequest request
    ) {

        return buildResponse(
                HttpStatus.NOT_FOUND,
                "USER_NOT_FOUND",
                "Kullanıcı bulunamadı.",
                request,
                Map.of()
        );
    }
        @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiErrorResponse> handleTypeMismatch(
            MethodArgumentTypeMismatchException exception,
            HttpServletRequest request
    ) {

        return buildResponse(
                HttpStatus.BAD_REQUEST,
                "INVALID_PARAMETER",
                "İstek parametresi geçersiz.",
                request,
                Map.of(
                        exception.getName(),
                        "Parametre uygun veri tipinde olmalıdır."
                )
        );
    }
        @ExceptionHandler({
            StaleUserVersionException.class,
            StaleItemVersionException.class,
            OptimisticLockingFailureException.class
    })
    public ResponseEntity<ApiErrorResponse> handleVersionConflict(
            HttpServletRequest request
    ) {

        return buildResponse(
                HttpStatus.CONFLICT,
                "VERSION_CONFLICT",
                "Kayıt başka bir işlem tarafından güncellendi. "
                        + "Lütfen bilgileri yenileyiniz.",
                request,
                Map.of()
        );
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ApiErrorResponse> handleAccessDenied(
            HttpServletRequest request
    ) {

        return buildResponse(
                HttpStatus.FORBIDDEN,
                "ACCESS_DENIED",
                "Bu işlemi gerçekleştirme yetkiniz bulunmamaktadır.",
                request,
                Map.of()
        );
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ApiErrorResponse> handleMissingParameter(
            MissingServletRequestParameterException exception,
            HttpServletRequest request
    ) {

        return buildResponse(
                HttpStatus.BAD_REQUEST,
                "MISSING_PARAMETER",
                "Zorunlu istek parametresi eksik.",
                request,
                Map.of(
                        exception.getParameterName(),
                        "Bu parametre zorunludur."
                )
        );
    }
        @ExceptionHandler(InvalidItemException.class)
    public ResponseEntity<ApiErrorResponse> handleInvalidItem(
            InvalidItemException exception,
            HttpServletRequest request
    ) {

        return buildResponse(
                HttpStatus.BAD_REQUEST,
                "INVALID_ITEM",
                exception.getMessage(),
                request,
                Map.of()
        );
    }
        @ExceptionHandler(ItemNotFoundException.class)
    public ResponseEntity<ApiErrorResponse> handleItemNotFound(
            HttpServletRequest request
    ) {

        return buildResponse(
                HttpStatus.NOT_FOUND,
                "ITEM_NOT_FOUND",
                "İlan bulunamadı.",
                request,
                Map.of()
        );
    }
        @ExceptionHandler(InvalidItemStateException.class)
    public ResponseEntity<ApiErrorResponse> handleInvalidItemState(
            InvalidItemStateException exception,
            HttpServletRequest request
    ) {

        return buildResponse(
                HttpStatus.CONFLICT,
                "INVALID_ITEM_STATE",
                exception.getMessage(),
                request,
                Map.of()
        );
    }
        @ExceptionHandler(InvalidPhotoException.class)
    public ResponseEntity<ApiErrorResponse> handleInvalidPhoto(
            InvalidPhotoException exception,
            HttpServletRequest request
    ) {

        return buildResponse(
                HttpStatus.BAD_REQUEST,
                "INVALID_PHOTO",
                exception.getMessage(),
                request,
                Map.of()
        );
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ApiErrorResponse> handleUploadSizeExceeded(
            MaxUploadSizeExceededException exception,
            HttpServletRequest request
    ) {

        return buildResponse(
                HttpStatus.valueOf(413),
                "FILE_TOO_LARGE",
                "Fotoğraf boyutu 5 MB değerini aşamaz.",
                request,
                Map.of()
        );
    }
        @ExceptionHandler(FileStorageException.class)
    public ResponseEntity<ApiErrorResponse> handleFileStorage(
            FileStorageException exception,
            HttpServletRequest request
    ) {

        return buildResponse(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "FILE_STORAGE_ERROR",
                "Fotoğraf depolama işlemi gerçekleştirilemedi.",
                request,
                Map.of()
        );
    }
        @ExceptionHandler(ItemPhotoNotFoundException.class)
    public ResponseEntity<ApiErrorResponse> handleItemPhotoNotFound(
            ItemPhotoNotFoundException exception,
            HttpServletRequest request
    ) {

        return buildResponse(
                HttpStatus.NOT_FOUND,
                "ITEM_PHOTO_NOT_FOUND",
                exception.getMessage(),
                request,
                Map.of()
        );
    }
        @ExceptionHandler(ClaimNotFoundException.class)
    public ResponseEntity<ApiErrorResponse> handleClaimNotFound(
            ClaimNotFoundException exception,
            HttpServletRequest request
    ) {

        return buildResponse(
                HttpStatus.NOT_FOUND,
                "CLAIM_NOT_FOUND",
                exception.getMessage(),
                request,
                Map.of()
        );
    }

    @ExceptionHandler(DuplicateClaimException.class)
    public ResponseEntity<ApiErrorResponse> handleDuplicateClaim(
            DuplicateClaimException exception,
            HttpServletRequest request
    ) {

        return buildResponse(
                HttpStatus.CONFLICT,
                "DUPLICATE_CLAIM",
                exception.getMessage(),
                request,
                Map.of()
        );
    }

    @ExceptionHandler(InvalidClaimStateException.class)
    public ResponseEntity<ApiErrorResponse> handleInvalidClaimState(
            InvalidClaimStateException exception,
            HttpServletRequest request
    ) {

        return buildResponse(
                HttpStatus.CONFLICT,
                "INVALID_CLAIM_STATE",
                exception.getMessage(),
                request,
                Map.of()
        );
    }
    private ResponseEntity<ApiErrorResponse> buildResponse(
            HttpStatus status,
            String code,
            String message,
            HttpServletRequest request,
            Map<String, String> fieldErrors
    ) {

        ApiErrorResponse response = new ApiErrorResponse(
                Instant.now(),
                status.value(),
                code,
                message,
                request.getRequestURI(),
                fieldErrors
        );

        return ResponseEntity.status(status).body(response);
    }
}