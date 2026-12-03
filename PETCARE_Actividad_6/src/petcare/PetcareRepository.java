package petcare;

import java.util.List;
import java.util.Optional;

public interface PetcareRepository {
    List<Provider> findProviders();
    Optional<Provider> findProviderById(int id);
    List<ServiceRequest> findRequests();
    Optional<ServiceRequest> findRequestById(int id);
    void saveRequest(ServiceRequest request);
    int nextRequestId();
}
