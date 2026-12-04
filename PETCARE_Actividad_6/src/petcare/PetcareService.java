package petcare;

import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

public class PetcareService {
    /** Franjas horarias ofrecidas por la interfaz; cualquier otro valor se rechaza. */
    public static final List<String> TIME_SLOTS = List.of(
            "08:00 - 10:00", "10:00 - 12:00", "13:00 - 15:00", "15:00 - 17:00");
    private static final int MAX_NAME_LENGTH = 60;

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
        if (owner.trim().length() > MAX_NAME_LENGTH || petName.trim().length() > MAX_NAME_LENGTH) {
            throw new IllegalArgumentException(
                    "Los nombres no pueden superar " + MAX_NAME_LENGTH + " caracteres.");
        }
        if (date.isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("La fecha no puede estar en el pasado.");
        }
        if (!TIME_SLOTS.contains(timeSlot.trim())) {
            throw new IllegalArgumentException("La franja horaria seleccionada no es válida.");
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
            status = RequestStatus.valueOf(safe(newStatus).trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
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
        switch (safe(action).trim().toLowerCase(Locale.ROOT)) {
            case "approve" -> changeProviderStatus(provider,
                    ProviderStatus.PENDING, ProviderStatus.ACTIVE, "aprobar");
            case "suspend" -> changeProviderStatus(provider,
                    ProviderStatus.ACTIVE, ProviderStatus.SUSPENDED, "suspender");
            case "reactivate" -> changeProviderStatus(provider,
                    ProviderStatus.SUSPENDED, ProviderStatus.ACTIVE, "reactivar");
            default -> throw new IllegalArgumentException("Acción de proveedor no válida.");
        }
        return provider;
    }

    public List<Provider> allProvidersForAdmin() {
        return repository.findProviders();
    }

    /** Aplica una transición de estado solo si el proveedor está en el estado de origen esperado. */
    private void changeProviderStatus(Provider provider, ProviderStatus from,
                                      ProviderStatus to, String verb) {
        if (provider.getStatus() != from) {
            throw new IllegalArgumentException("No se puede " + verb
                    + " este proveedor en su estado actual.");
        }
        provider.setStatus(to);
    }

    private String safe(String value) {
        return value == null ? "" : value;
    }
}
