package ra.edu.controller;

import io.github.resilience4j.ratelimiter.annotation.RateLimiter;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import ra.edu.exception.ApiResponseError;

import java.util.List;

@RestController
@RequestMapping("/api/v1/doctors")
public class DoctorSearchController {

    @GetMapping("/search")
    @RateLimiter(name = "searchDoctorLimit", fallbackMethod = "searchDoctorFallback")
    public ResponseEntity<List<?>> searchDoctors(@RequestParam String keyword) {
        // Gọi sang Doctor-Service để tìm kiếm bác sĩ
        return ResponseEntity.ok(List.of("Dr. A", "Dr. B", "Dr. C"));
    }

    // Fallback khi vượt quá giới hạn
    public ResponseEntity<ApiResponseError> searchDoctorFallback(String keyword, Exception e) {
        ApiResponseError error = new ApiResponseError(
                HttpStatus.TOO_MANY_REQUESTS.value(),
                "Bạn đã gọi API quá nhiều lần. Vui lòng thử lại sau ít phút."
        );
        return new ResponseEntity<>(error, HttpStatus.TOO_MANY_REQUESTS);
    }
}
