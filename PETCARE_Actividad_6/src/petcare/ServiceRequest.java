package petcare;

import java.time.LocalDate;
import java.time.LocalDateTime;

public class ServiceRequest {
    private final int id;
    private final String owner;
    private final String petName;
    private final String serviceType;
    private final int providerId;
    private final String providerName;
    private final LocalDate date;
    private final String timeSlot;
    private final LocalDateTime createdAt;
    private RequestStatus status;

    public ServiceRequest(int id, String owner, String petName, String serviceType,
                          int providerId, String providerName, LocalDate date,
                          String timeSlot) {
        this.id = id;
        this.owner = owner;
        this.petName = petName;
        this.serviceType = serviceType;
        this.providerId = providerId;
        this.providerName = providerName;
        this.date = date;
        this.timeSlot = timeSlot;
        this.createdAt = LocalDateTime.now();
        this.status = RequestStatus.PENDING;
    }

    public int getId() { return id; }
    public String getOwner() { return owner; }
    public String getPetName() { return petName; }
    public String getServiceType() { return serviceType; }
    public int getProviderId() { return providerId; }
    public String getProviderName() { return providerName; }
    public LocalDate getDate() { return date; }
    public String getTimeSlot() { return timeSlot; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public RequestStatus getStatus() { return status; }
    public void setStatus(RequestStatus status) { this.status = status; }
}
