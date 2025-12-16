	package hospital;
import java.io.*;
import java.nio.file.*;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

// ==========================================
// 1. CUSTOM EXCEPTIONS [cite: 103]
// ==========================================
class BedUnavailableException extends Exception {
    public BedUnavailableException(String message) { super(message); }
}

class InvalidPatientStateException extends Exception {
    public InvalidPatientStateException(String message) { super(message); }
}

// ==========================================
// 2. MODEL LAYER 
// ==========================================
// Base class for all people
abstract class Person {
    protected String id;
    protected String name;

    public Person(String id, String name) {
        this.id = id;
        this.name = name;
    }
    public String getName() { return name; }
}

// Enum for Ward types to act as keys in the Map
enum WardType {
    ICU(5000), GENERAL(1000), PRIVATE(2500);
    
    public final double dailyRate;
    WardType(double dailyRate) { this.dailyRate = dailyRate; }
}

// Patient Entity extending Person
class Patient extends Person {
    private LocalDate admissionDate;
    private WardType ward;
    private boolean isDischarged;

    public Patient(String id, String name, WardType ward, LocalDate admissionDate) {
        super(id, name);
        this.ward = ward;
        this.admissionDate = admissionDate;
        this.isDischarged = false;
    }

    public WardType getWard() { return ward; }
    public LocalDate getAdmissionDate() { return admissionDate; }
    public boolean isDischarged() { return isDischarged; }
    public void setDischarged(boolean discharged) { isDischarged = discharged; }
    
    @Override
    public String toString() {
        return String.format("ID: %s | Name: %s | Ward: %s | Admitted: %s", id, name, ward, admissionDate);
    }
}

// ==========================================
// 3. DESIGN PATTERNS: STRATEGY & OBSERVER 
// ==========================================

// --- Strategy Pattern for Billing ---
interface BillingStrategy {
    double calculateFinalBill(double baseAmount);
}

class StandardBilling implements BillingStrategy {
    @Override
    public double calculateFinalBill(double baseAmount) {
        return baseAmount; // No discount
    }
}

class InsuranceBilling implements BillingStrategy {
    @Override
    public double calculateFinalBill(double baseAmount) {
        return baseAmount * 0.5; // 50% covered by insurance
    }
}

// --- Observer Pattern for Bed Alerts ---
interface BedObserver {
    void onBedStatusChange(String message);
}

class HospitalAdmin implements BedObserver {
    @Override
    public void onBedStatusChange(String message) {
        System.out.println("[ALERT] Admin Notification: " + message);
        // In a real app, this would log to logs/activity.log [cite: 628]
    }
}

// ==========================================
// 4. SERVICE LAYER 
// ==========================================

// Generic Service Interface
interface Service<T> {
    void add(T item) throws Exception;
    List<T> getAll();
}

// Abstract Billing Service
abstract class BillingService {
    protected BillingStrategy strategy;

    public void setBillingStrategy(BillingStrategy strategy) {
        this.strategy = strategy;
    }

    public abstract double generateBill(Patient p, LocalDate dischargeDate);
}

// Main Logic Class
class HospitalManager extends BillingService implements Service<Patient> {
    // Core Collection: Map<Ward, List<Patient>> 
    private Map<WardType, List<Patient>> wardAllocation;
    private final int MAX_CAPACITY_PER_WARD = 5; // Simplified capacity
    private List<BedObserver> observers = new ArrayList<>();

    public HospitalManager() {
        wardAllocation = new HashMap<>();
        for (WardType w : WardType.values()) {
            wardAllocation.put(w, new ArrayList<>());
        }
        // Register default observer
        observers.add(new HospitalAdmin());
    }

    // Logic: Admit Patient
    @Override
    public void add(Patient p) throws BedUnavailableException {
        List<Patient> patientsInWard = wardAllocation.get(p.getWard());
        
        // Arrays/Logic for checking capacity
        if (patientsInWard.size() >= MAX_CAPACITY_PER_WARD) {
            notifyObservers("Ward " + p.getWard() + " is FULL! Cannot admit " + p.getName());
            throw new BedUnavailableException("No beds available in " + p.getWard());
        }
        
        patientsInWard.add(p);
        System.out.println("Admitted " + p.getName() + " to " + p.getWard());
    }

    @Override
    public List<Patient> getAll() {
        return wardAllocation.values().stream()
                .flatMap(List::stream)
                .collect(Collectors.toList());
    }

    // Logic: Discharge and Calculate Bill 
    public void dischargePatient(String patientId) throws InvalidPatientStateException {
        Patient patient = getAll().stream()
                .filter(p -> p.id.equals(patientId) && !p.isDischarged())
                .findFirst()
                .orElseThrow(() -> new InvalidPatientStateException("Patient not found or already discharged."));

        patient.setDischarged(true);
        LocalDate today = LocalDate.now();
        
        // Calculate bill
        double amount = generateBill(patient, today);
        
        // Write to billing.txt 
        writeBillingReport(patient, amount);
        
        // Remove from active ward list for bed availability
        wardAllocation.get(patient.getWard()).remove(patient);
        System.out.println("Discharged " + patient.getName() + ". Total Bill: $" + amount);
    }

    // Calculation Logic: Days * Rate 
    @Override
    public double generateBill(Patient p, LocalDate dischargeDate) {
        long days = ChronoUnit.DAYS.between(p.getAdmissionDate(), dischargeDate);
        if (days == 0) days = 1; // Minimum 1 day charge
        
        double baseCost = days * p.getWard().dailyRate;
        
        // Use Strategy (Standard is default if null)
        if (strategy == null) strategy = new StandardBilling();
        return strategy.calculateFinalBill(baseCost);
    }

    // Analytics: Streams for occupancy % 
    public void showAnalytics() {
        System.out.println("\n--- Hospital Occupancy Analytics ---");
        wardAllocation.forEach((ward, patients) -> {
            double occupancy = ((double) patients.size() / MAX_CAPACITY_PER_WARD) * 100;
            System.out.printf("Ward: %-10s | Patients: %d | Occupancy: %.1f%%\n", 
                              ward, patients.size(), occupancy);
        });
    }

    private void notifyObservers(String msg) {
        for (BedObserver obs : observers) obs.onBedStatusChange(msg);
    }

    // File I/O: Write billing.txt 
    private void writeBillingReport(Patient p, double amount) {
        try (BufferedWriter writer = new BufferedWriter(new FileWriter("billing.txt", true))) {
            writer.write(String.format("ID: %s, Name: %s, Bill: $%.2f, Date: %s\n", 
                         p.id, p.getName(), amount, LocalDate.now()));
        } catch (IOException e) {
            System.err.println("Error writing billing file: " + e.getMessage());
        }
    }
    
    // Simulating Load from CSV [cite: 94]
    public void loadPatientsFromCsv(String filename) {
        // Mock implementation for demo purposes
        // In real project: Read line by line, split by comma, create Patient objects
        System.out.println("Loading patients from " + filename + "...");
    }
}

// ==========================================
// 5. CLI FLOW [cite: 91]
// ==========================================
public class HospitalApp {
    public static void main(String[] args) {
        HospitalManager manager = new HospitalManager();
        Scanner scanner = new Scanner(System.in);
        
        // Load initial data (Simulated)
        manager.loadPatientsFromCsv("patients.csv");
        
        boolean running = true;
        while (running) {
            System.out.println("\n--- Hospital Patient Record System ---");
            System.out.println("1. Admit Patient");
            System.out.println("2. Discharge Patient");
            System.out.println("3. List All Patients");
            System.out.println("4. Show Occupancy Analytics");
            System.out.println("5. Exit");
            System.out.print("Select Option: ");
            
            String choice = scanner.nextLine();
            
            try {
                switch (choice) {
                    case "1":
                        System.out.print("Enter ID: ");
                        String id = scanner.nextLine();
                        System.out.print("Enter Name: ");
                        String name = scanner.nextLine();
                        System.out.print("Enter Ward (ICU/GENERAL/PRIVATE): ");
                        WardType ward = WardType.valueOf(scanner.nextLine().toUpperCase());
                        
                        Patient newP = new Patient(id, name, ward, LocalDate.now());
                        manager.add(newP);
                        break;
                        
                    case "2":
                        System.out.print("Enter Patient ID to discharge: ");
                        String disId = scanner.nextLine();
                        System.out.print("Has Insurance? (yes/no): ");
                        boolean hasIns = scanner.nextLine().equalsIgnoreCase("yes");
                        
                        // Apply Strategy Pattern dynamically
                        if (hasIns) manager.setBillingStrategy(new InsuranceBilling());
                        else manager.setBillingStrategy(new StandardBilling());
                        
                        manager.dischargePatient(disId);
                        break;
                        
                    case "3":
                        manager.getAll().forEach(System.out::println);
                        break;
                        
                    case "4":
                        manager.showAnalytics();
                        break;
                        
                    case "5":
                        running = false;
                        System.out.println("System shutting down...");
                        break;
                        
                    default:
                        System.out.println("Invalid option.");
                }
            } catch (IllegalArgumentException e) {
                System.out.println("Error: Invalid Ward Type entered.");
            } catch (Exception e) {
                System.out.println("Error: " + e.getMessage());
            }
        }
        scanner.close();
    }
}