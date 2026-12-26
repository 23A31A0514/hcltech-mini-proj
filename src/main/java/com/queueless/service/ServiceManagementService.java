package com.queueless.service;

import com.queueless.dto.ServiceRequest;
import com.queueless.dto.ServiceResponse;
import com.queueless.entity.Appointment;
import com.queueless.entity.AppointmentStatus;
import com.queueless.entity.CollegeService;
import com.queueless.exception.BusinessException;
import com.queueless.exception.DuplicateResourceException;
import com.queueless.exception.ResourceNotFoundException;
import com.queueless.repository.AppointmentRepository;
import com.queueless.repository.ServiceRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Service
public class ServiceManagementService {

    private final ServiceRepository serviceRepository;
    private final AppointmentRepository appointmentRepository;

    public ServiceManagementService(ServiceRepository serviceRepository,
                                    AppointmentRepository appointmentRepository) {
        this.serviceRepository = serviceRepository;
        this.appointmentRepository = appointmentRepository;
    }

    @Transactional(readOnly = true)
    public List<ServiceResponse> getActiveServices() {
        return serviceRepository.findByActiveTrueOrderByNameAsc().stream()
                .map(this::enrichService)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ServiceResponse> getAllServicesForAdmin() {
        return serviceRepository.findAllByOrderByCreatedAtAsc().stream()
                .map(this::enrichService)
                .toList();
    }

    @Transactional(readOnly = true)
    public ServiceResponse getServiceById(Long id) {
        CollegeService service = findEntityById(id);
        return enrichService(service);
    }

    @Transactional(readOnly = true)
    public CollegeService findEntityById(Long id) {
        return serviceRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Service not found with ID: " + id));
    }

    @Transactional
    public ServiceResponse createService(ServiceRequest req) {
        String name = req.getName().trim();
        String code = req.getCode().trim().toUpperCase();

        if (serviceRepository.existsByNameIgnoreCase(name)) {
            throw new DuplicateResourceException("A service with this name already exists.");
        }
        if (serviceRepository.existsByCodeIgnoreCase(code)) {
            throw new DuplicateResourceException("A service with code '" + code + "' already exists.");
        }

        CollegeService service = new CollegeService();
        service.setCode(code);
        service.setName(name);
        service.setDescription(req.getDescription().trim());
        service.setIcon(sanitizeIcon(req.getIcon()));
        service.setAverageProcessingMinutes(req.getAverageProcessingMinutes());
        service.setDailyCapacity(req.getDailyCapacity());
        service.setActive(req.getActive() == null || req.getActive());

        CollegeService saved = serviceRepository.save(service);
        return enrichService(saved);
    }

    @Transactional
    public ServiceResponse updateService(Long id, ServiceRequest req) {
        CollegeService service = findEntityById(id);
        String newName = req.getName().trim();
        String newCode = req.getCode().trim().toUpperCase();

        if (!service.getName().equalsIgnoreCase(newName) && serviceRepository.existsByNameIgnoreCase(newName)) {
            throw new DuplicateResourceException("Another service already uses the name '" + newName + "'.");
        }
        if (!service.getCode().equalsIgnoreCase(newCode) && serviceRepository.existsByCodeIgnoreCase(newCode)) {
            throw new DuplicateResourceException("Another service already uses the code '" + newCode + "'.");
        }

        service.setCode(newCode);
        service.setName(newName);
        service.setDescription(req.getDescription().trim());
        service.setIcon(sanitizeIcon(req.getIcon()));
        service.setAverageProcessingMinutes(req.getAverageProcessingMinutes());
        service.setDailyCapacity(req.getDailyCapacity());
        if (req.getActive() != null) {
            service.setActive(req.getActive());
        }

        CollegeService saved = serviceRepository.save(service);
        return enrichService(saved);
    }

    @Transactional
    public void deleteService(Long id) {
        CollegeService service = findEntityById(id);
        long appointmentCount = appointmentRepository.countByServiceId(id);
        if (appointmentCount > 0) {
            throw new BusinessException(
                    "Cannot delete '" + service.getName() + "' because it has " + appointmentCount +
                    " appointment record(s). Please deactivate the service instead to preserve history."
            );
        }
        serviceRepository.delete(service);
    }

    private ServiceResponse enrichService(CollegeService service) {
        LocalDate today = LocalDate.now();
        long todayBooked = appointmentRepository.countByServiceIdAndBookingDateAndStatusNot(
                service.getId(), today, AppointmentStatus.CANCELLED);
        long waiting = appointmentRepository.findByServiceIdAndBookingDateAndStatusOrderByTokenSequenceAsc(
                service.getId(), today, AppointmentStatus.WAITING).size();
        Optional<Appointment> serving = appointmentRepository
                .findFirstByServiceIdAndBookingDateAndStatusOrderByTokenSequenceAsc(
                        service.getId(), today, AppointmentStatus.SERVING);
        long total = appointmentRepository.countByServiceId(service.getId());
        return DtoMapper.toServiceResponse(
                service,
                todayBooked,
                waiting,
                serving.map(Appointment::getTokenNumber).orElse(null),
                total
        );
    }

    private String sanitizeIcon(String icon) {
        if (icon == null || icon.isBlank()) {
            return "bi-building";
        }
        String trimmed = icon.trim();
        return trimmed.startsWith("bi-") ? trimmed : "bi-building";
    }
}
