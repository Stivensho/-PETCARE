package petcare;

import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

public class PetcareService {
    private final PetcareRepository repository;

    public PetcareService(PetcareRepository repository) {
        this.repository = repository;
    }

    public List<Provider> searchProviders(String type, String text) {
        String normalizedType = safe(type).toLowerCase(Locale.ROOT);
        String normalizedText = safe(text).toLowerCase(Locale.ROOT);

        return repository.findProviders().stream()
                .filter(p -> p.getStatus() == ProviderStatus.ACTIVE)
                .filter(p -> normalizedType.isBlank()
                        || p.getServiceType().toLowerCase(Locale.ROOT).contains(normalizedType))
                .filter(p -> normalizedText.isBlank()
                        || p.getName().toLowerCase(Locale.ROOT).contains(normalizedText)
                        || p.getLocation().toLowerCase(Locale.ROOT).contains(normalizedText))
                .collect(Collectors.toList());
    }

    public ServiceRequest createRequest(String owner, String petName, int providerId,
                                        LocalDate date, String timeSlot) {
        if (safe(owner).isBlank() || safe(petName).isBlank()
                || date == null || safe(timeSlot).isBlank()) {
            throw new IllegalArgumentException("Complete todos los datos de la solicitud.");
        }
        if (date.isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("La fecha no puede estar en el pasado.");
        }

        Provider provider = repository.findProviderById(providerId)
                .orElseThrow(() -> new IllegalArgumentException("Proveedor no encontrado."));
        if (provider.getStatus() != ProviderStatus.ACTIVE) {
            throw new IllegalArgumentException("El proveedor no está activo.");
        }

        ServiceRequest request = new ServiceRequest(
                repository.nextRequestId(), owner.trim(), petName.trim(),
                provider.getServiceType(), provider.getId(), provider.getName(),
                date, timeSlot.trim());
        repository.saveRequest(request);
        return request;
    }

    public List<ServiceRequest> requestsForOwner(String owner) {
        String name = safe(owner).trim().toLowerCase(Locale.ROOT);
        return repository.findRequests().stream()
                .filter(r -> r.getOwner().toLowerCase(Locale.ROOT).equals(name))
                .collect(Collectors.toList());
    }

    public List<ServiceRequest> allRequests() {
        return repository.findRequests();
    }

    public ServiceRequest updateRequestStatus(int requestId, String newStatus) {
        ServiceRequest request = repository.findRequestById(requestId)
                .orElseThrow(() -> new IllegalArgumentException("Solicitud no encontrada."));
        RequestStatus status;
        try {
            status = RequestStatus.valueOf(newStatus.toUpperCase(Locale.ROOT));
        } catch (Exception ex) {
            throw new IllegalArgumentException("Estado de solicitud no válido.");
        }
        if (request.getStatus() != RequestStatus.PENDING) {
            throw new IllegalArgumentException("Solo se pueden responder solicitudes pendientes.");
        }
        if (status != RequestStatus.ACCEPTED && status != RequestStatus.REJECTED
                && status != RequestStatus.CANCELLED) {
            throw new IllegalArgumentException("La respuesta debe ser Aceptada, Rechazada o Cancelada.");
        }
        request.setStatus(status);
        return request;
    }

    public Provider updateProviderStatus(int providerId, String action) {
        Provider provider = repository.findProviderById(providerId)
                .orElseThrow(() -> new IllegalArgumentException("Proveedor no encontrado."));
        switch (safe(action).toLowerCase(Locale.ROOT)) {
            case "approve" -> provider.setStatus(ProviderStatus.ACTIVE);
            case "suspend" -> provider.setStatus(ProviderStatus.SUSPENDED);
            case "reactivate" -> provider.setStatus(ProviderStatus.ACTIVE);
            default -> throw new IllegalArgumentException("Acción de proveedor no válida.");
        }
        return provider;
    }

    public List<Provider> allProvidersForAdmin() {
        return repository.findProviders();
    }

    private String safe(String value) {
        return value == null ? "" : value;
    }
}
