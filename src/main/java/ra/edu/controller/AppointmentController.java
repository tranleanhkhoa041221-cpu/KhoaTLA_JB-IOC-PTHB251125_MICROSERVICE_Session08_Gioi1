package ra.edu.controller;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.server.ResponseStatusException;
import ra.edu.dto.AppointmentRequest;
import ra.edu.exception.ApiResponseError;
import ra.edu.model.Appointment;
import ra.edu.repository.AppointmentRepository;

import java.time.LocalDateTime;

@RestController
@RequestMapping("/api/v1/appointments")
public class AppointmentController {

    private final AppointmentRepository appointmentRepository;
    private final RestTemplate restTemplate;

    public AppointmentController(AppointmentRepository appointmentRepository, RestTemplate restTemplate) {
        this.appointmentRepository = appointmentRepository;
        this.restTemplate = restTemplate;
    }


    // get appointment by





//    @GetMapping("/{id}")
//    public ResponseEntity<Appointment> getAppointmentById(@PathVariable Long id) {
//
//
////    @GetMapping("/{id}")
////    public ResponseEntity<Appointment> getAppointmentById(@PathVariable Long id) {
////        return appointmentRepository.findById(id)
////                .map(appointment -> ResponseEntity.ok().body(appointment))
////                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Appointment not found"));
////    }




    @PostMapping
    public ResponseEntity<Appointment> createAppointment(@Valid @RequestBody AppointmentRequest request) {
        // Check patient exists
        try {
            restTemplate.getForEntity("http://patient-service/api/v1/patients/{id}", Object.class, request.getPatientId());
        } catch (org.springframework.web.client.HttpClientErrorException e) {
            if (e.getStatusCode() == HttpStatus.NOT_FOUND) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Patient not found");
            }
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Patient service error");
        } catch (HttpServerErrorException e) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Patient service error");
        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Patient service unavailable");
        }

        // Check doctor exists
        try {
            restTemplate.getForEntity("http://doctor-service/api/v1/doctors/{id}", Object.class, request.getDoctorId());
        } catch (org.springframework.web.client.HttpClientErrorException e) {
            if (e.getStatusCode() == HttpStatus.NOT_FOUND) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Doctor not found");
            }
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Doctor service error");
        } catch (HttpServerErrorException e) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Doctor service error");
        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Doctor service unavailable");
        }

        Appointment appointment = new Appointment();
        appointment.setPatientId(request.getPatientId());
        appointment.setDoctorId(request.getDoctorId());
        appointment.setAppointmentDate(request.getAppointmentDate() != null ? request.getAppointmentDate() : LocalDateTime.now());
        appointment.setReason(request.getReason());
        appointment.setStatus("PENDING");

        Appointment saved = appointmentRepository.save(appointment);
        return new ResponseEntity<>(saved, HttpStatus.CREATED);
    }

    @PostMapping("/book/{doctorId}")
    @CircuitBreaker(name = "doctorServiceCB", fallbackMethod = "doctorServiceFallback")
    public ResponseEntity<?> bookAppointment(@PathVariable Long doctorId) {
        // Gọi sang Doctor-Service
        restTemplate.getForEntity("http://doctor-service/api/v1/doctors/{id}", Object.class, doctorId);
        return ResponseEntity.ok("Đặt lịch thành công với bác sĩ ID: " + doctorId);
    }

    // Fallback khi Circuit Breaker mở hoặc service lỗi
    public ResponseEntity<?> doctorServiceFallback(Long doctorId, Throwable t) {
        return ResponseEntity
                .status(HttpStatus.SERVICE_UNAVAILABLE)
                .body("Doctor-Service hiện không khả dụng. Vui lòng thử lại sau.");
    }

    @GetMapping("/doctor/{id}")
    @CircuitBreaker(name = "doctorServiceCB", fallbackMethod = "getDoctorFallback")
    public ResponseEntity<Object> getDoctor(@PathVariable Long id) {
        Object doctor = restTemplate.getForObject("http://doctor-service/api/v1/doctors/{id}", Object.class, id);
        return ResponseEntity.ok(doctor);
    }

    // Fallback method khi Circuit Breaker mở hoặc service lỗi
    public ResponseEntity<ApiResponseError> getDoctorFallback(Long id, Exception e) {
        ApiResponseError error = new ApiResponseError(
                HttpStatus.SERVICE_UNAVAILABLE.value(),
                "Hiện tại không thể kiểm tra thông tin bác sĩ, vui lòng thử lại sau vài giây"
        );
        return new ResponseEntity<>(error, HttpStatus.SERVICE_UNAVAILABLE);
    }


}
