package petcare;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class InMemoryPetcareRepository implements PetcareRepository {
    private final List<Provider> providers = new ArrayList<>();
    private final List<ServiceRequest> requests = new ArrayList<>();
    private int requestSequence = 1;

    public InMemoryPetcareRepository() {
        providers.add(new Provider(1, "Clínica Vet Chapinero",
                "Consulta veterinaria", "Chapinero", 65000,
                "Lun-Sáb · 8:00 a 18:00", 4.8, ProviderStatus.ACTIVE));
        providers.add(new Provider(2, "VetCare La Soledad",
                "Consulta veterinaria", "Teusaquillo", 72000,
                "Lun-Dom · 7:00 a 20:00", 4.6, ProviderStatus.ACTIVE));
        providers.add(new Provider(3, "Huellitas Centro Veterinario",
                "Consulta veterinaria", "Barrios Unidos", 58000,
                "Lun-Vie · 9:00 a 17:00", 0.0, ProviderStatus.PENDING));
        providers.add(new Provider(4, "Peluquería Patitas",
                "Peluquería", "Chapinero", 45000,
                "Mar-Sáb · 9:00 a 17:00", 4.7, ProviderStatus.ACTIVE));
        providers.add(new Provider(5, "Paseos Huellitas",
                "Paseos", "Teusaquillo", 22000,
                "Lun-Dom · 6:00 a 18:00", 4.5, ProviderStatus.ACTIVE));
    }

    @Override
    public List<Provider> findProviders() {
        return new ArrayList<>(providers);
    }

    @Override
    public Optional<Provider> findProviderById(int id) {
        return providers.stream().filter(p -> p.getId() == id).findFirst();
    }

    @Override
    public List<ServiceRequest> findRequests() {
        return new ArrayList<>(requests);
    }

    @Override
    public Optional<ServiceRequest> findRequestById(int id) {
        return requests.stream().filter(r -> r.getId() == id).findFirst();
    }

    @Override
    public void saveRequest(ServiceRequest request) {
        requests.add(request);
    }

    @Override
    public int nextRequestId() {
        return requestSequence++;
    }
}
