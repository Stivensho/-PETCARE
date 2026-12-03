package petcare;

public class Provider {
    private final int id;
    private final String name;
    private final String serviceType;
    private final String location;
    private final int price;
    private final String schedule;
    private final double rating;
    private ProviderStatus status;

    public Provider(int id, String name, String serviceType, String location,
                    int price, String schedule, double rating,
                    ProviderStatus status) {
        this.id = id;
        this.name = name;
        this.serviceType = serviceType;
        this.location = location;
        this.price = price;
        this.schedule = schedule;
        this.rating = rating;
        this.status = status;
    }

    public int getId() { return id; }
    public String getName() { return name; }
    public String getServiceType() { return serviceType; }
    public String getLocation() { return location; }
    public int getPrice() { return price; }
    public String getSchedule() { return schedule; }
    public double getRating() { return rating; }
    public ProviderStatus getStatus() { return status; }
    public void setStatus(ProviderStatus status) { this.status = status; }
}
