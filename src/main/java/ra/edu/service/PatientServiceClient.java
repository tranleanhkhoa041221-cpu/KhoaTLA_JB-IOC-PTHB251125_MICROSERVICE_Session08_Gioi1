package ra.edu.service;

import io.github.resilience4j.retry.annotation.Retry;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import ra.edu.exception.ApiResponseError;

@Service
@RequiredArgsConstructor
public class PatientServiceClient {
    private final RestTemplate restTemplate;

    @Retry(name = "patientRetry", fallbackMethod = "patientFallback")
    public ResponseEntity<Object> getPatient(Long patientId) {
        Object patient = restTemplate.getForObject(
                "http://patient-service/api/v1/patients/{id}",
                Object.class,
                patientId
        );
        return ResponseEntity.ok(patient);
    }

    // Fallback khi retry hết số lần mà vẫn lỗi
    public ResponseEntity<ApiResponseError> patientFallback(Long patientId, Exception e) {
        ApiResponseError error = new ApiResponseError(
                HttpStatus.SERVICE_UNAVAILABLE.value(),
                "Patient-Service hiện không khả dụng. Vui lòng thử lại sau vài giây."
        );
        return new ResponseEntity<>(error, HttpStatus.SERVICE_UNAVAILABLE);
    }
}
