package petcare;

import java.time.LocalDate;
import java.util.List;
import java.util.function.Supplier;

/**
 * Pruebas automatizadas de la lógica de negocio (sin librerías externas).
 * Cada caso corresponde a un identificador de la tabla de pruebas del documento.
 *
 * Ejecución (desde la raíz del proyecto):
 *   javac --add-modules jdk.httpserver -d out src/petcare/*.java test/petcare/*.java
 *   java --add-modules jdk.httpserver -cp out petcare.PetcareServiceTest
 */
public class PetcareServiceTest {
    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) {
        LocalDate tomorrow = LocalDate.now().plusDays(1);

        run("P01", "Consultar proveedores por tipo de servicio", () -> {
            List<Provider> r = newService().searchProviders("Consulta veterinaria", "");
            // 2 activos de ese tipo; el tercero está pendiente y no debe aparecer
            return r.size() == 2 && r.stream().allMatch(p ->
                    p.getStatus() == ProviderStatus.ACTIVE
                            && p.getServiceType().equals("Consulta veterinaria"));
        });

        run("P02", "Buscar por nombre o ubicación", () -> {
            PetcareService s = newService();
            return s.searchProviders("", "chapinero").size() == 2
                    && s.searchProviders("", "patitas").size() == 1
                    && s.searchProviders("", "zzz").isEmpty();
        });

        run("P03", "Enviar solicitud con todos los datos", () -> {
            ServiceRequest r = newService().createRequest("María", "Luna", 1, tomorrow, "08:00 - 10:00");
            return r.getStatus() == RequestStatus.PENDING && r.getId() == 1
                    && r.getProviderName().equals("Clínica Vet Chapinero");
        });

        run("P04", "Enviar solicitud con campos vacíos", () -> {
            PetcareService s = newService();
            return rejects(() -> s.createRequest("", "Luna", 1, tomorrow, "08:00 - 10:00"))
                    && rejects(() -> s.createRequest("María", " ", 1, tomorrow, "08:00 - 10:00"))
                    && rejects(() -> s.createRequest("María", "Luna", 1, null, "08:00 - 10:00"))
                    && rejects(() -> s.createRequest("María", "Luna", 1, tomorrow, ""))
                    && rejects(() -> s.createRequest(null, null, 1, null, null));
        });

        run("P05", "Enviar solicitud con fecha pasada", () ->
                rejects(() -> newService().createRequest("María", "Luna", 1,
                        LocalDate.now().minusDays(1), "08:00 - 10:00")));

        run("P06", "Aceptar una solicitud pendiente", () -> {
            PetcareService s = newService();
            ServiceRequest r = s.createRequest("María", "Luna", 1, tomorrow, "08:00 - 10:00");
            s.updateRequestStatus(r.getId(), "ACCEPTED");
            return s.requestsForOwner("maría").get(0).getStatus() == RequestStatus.ACCEPTED;
        });

        run("P07", "Rechazar una solicitud pendiente", () -> {
            PetcareService s = newService();
            ServiceRequest r = s.createRequest("María", "Luna", 1, tomorrow, "08:00 - 10:00");
            s.updateRequestStatus(r.getId(), "REJECTED");
            return r.getStatus() == RequestStatus.REJECTED;
        });

        run("P08", "Aprobar un proveedor pendiente", () -> {
            PetcareService s = newService();
            s.updateProviderStatus(3, "approve");
            return s.searchProviders("Consulta veterinaria", "").size() == 3;
        });

        run("P09", "Suspender un proveedor activo", () -> {
            PetcareService s = newService();
            s.updateProviderStatus(1, "suspend");
            return s.searchProviders("Consulta veterinaria", "").size() == 1;
        });

        run("P10", "Reactivar un proveedor suspendido", () -> {
            PetcareService s = newService();
            s.updateProviderStatus(1, "suspend");
            s.updateProviderStatus(1, "reactivate");
            return s.searchProviders("Consulta veterinaria", "").size() == 2;
        });

        // Casos adicionales de reglas de negocio
        run("P11", "No se solicita a un proveedor no activo o inexistente", () -> {
            PetcareService s = newService();
            return rejects(() -> s.createRequest("María", "Luna", 3, tomorrow, "08:00 - 10:00"))
                    && rejects(() -> s.createRequest("María", "Luna", 99, tomorrow, "08:00 - 10:00"));
        });

        run("P12", "Una solicitud ya respondida no se puede responder otra vez", () -> {
            PetcareService s = newService();
            ServiceRequest r = s.createRequest("María", "Luna", 1, tomorrow, "08:00 - 10:00");
            s.updateRequestStatus(r.getId(), "ACCEPTED");
            return rejects(() -> s.updateRequestStatus(r.getId(), "REJECTED"));
        });

        run("P13", "Estados y acciones inválidos se rechazan", () -> {
            PetcareService s = newService();
            ServiceRequest r = s.createRequest("María", "Luna", 1, tomorrow, "08:00 - 10:00");
            return rejects(() -> s.updateRequestStatus(r.getId(), "PENDING"))
                    && rejects(() -> s.updateRequestStatus(r.getId(), "XYZ"))
                    && rejects(() -> s.updateRequestStatus(r.getId(), null))
                    && rejects(() -> s.updateRequestStatus(999, "ACCEPTED"))
                    && rejects(() -> s.updateProviderStatus(1, "borrar"));
        });

        run("P14", "Franja horaria fuera de la lista y nombres demasiado largos", () -> {
            PetcareService s = newService();
            return rejects(() -> s.createRequest("María", "Luna", 1, tomorrow, "03:00 - 04:00"))
                    && rejects(() -> s.createRequest("M".repeat(61), "Luna", 1, tomorrow, "08:00 - 10:00"));
        });

        run("P15", "Transiciones de proveedor solo desde el estado correcto", () -> {
            PetcareService s = newService();
            return rejects(() -> s.updateProviderStatus(1, "approve"))      // ya está activo
                    && rejects(() -> s.updateProviderStatus(1, "reactivate")) // no está suspendido
                    && rejects(() -> s.updateProviderStatus(3, "suspend"));   // está pendiente
        });

        run("P16", "Mis solicitudes solo muestra las del propietario indicado", () -> {
            PetcareService s = newService();
            s.createRequest("María", "Luna", 1, tomorrow, "08:00 - 10:00");
            s.createRequest("Carlos", "Rex", 5, tomorrow, "10:00 - 12:00");
            return s.requestsForOwner("María").size() == 1
                    && s.requestsForOwner("Carlos").size() == 1
                    && s.requestsForOwner("").isEmpty()
                    && s.allRequests().size() == 2;
        });

        System.out.println();
        System.out.println("Resultado: " + passed + " aprobadas, " + failed + " fallidas, "
                + (passed + failed) + " en total.");
        if (failed > 0) System.exit(1);
    }

    private static PetcareService newService() {
        return new PetcareService(new InMemoryPetcareRepository());
    }

    /** Devuelve true si la operación lanza IllegalArgumentException (rechazo esperado). */
    private static boolean rejects(Runnable action) {
        try {
            action.run();
            return false;
        } catch (IllegalArgumentException ex) {
            return true;
        }
    }

    private static void run(String id, String description, Supplier<Boolean> test) {
        boolean ok;
        try {
            ok = test.get();
        } catch (Exception ex) {
            ok = false;
            System.out.println("   (excepción inesperada: " + ex + ")");
        }
        if (ok) passed++; else failed++;
        System.out.println((ok ? "[APROBÓ] " : "[FALLÓ]  ") + id + " - " + description);
    }
}
