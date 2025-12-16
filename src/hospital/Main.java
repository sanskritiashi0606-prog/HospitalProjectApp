package Hospital;
import java.util.ArrayList;
import java.util.Scanner;
class Hospital {
    private int id;
    private String name;
    private int age;
    private String disease;

    public Hospital(int id, String name, int age, String disease) {
        this.id = id;
        this.name = name;
        this.age = age;
        this.disease = disease;
    }

    @Override
    public String toString() {
        return "Patient Added -- [ID: " + id + ", Name: " + name + 
               ", Age: " + age + ", Disease: " + disease + "]";
    }
}

class HospitalRecordSystem {
    private ArrayList<Hospital> patients = new ArrayList<>();

    public void addPatient(Hospital p) {
        patients.add(p);
        System.out.println("\n Patient added successfully!");
        System.out.println(p);
    }
}

// ---------------- Main Class ----------------
public class Main {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        HospitalRecordSystem hrs = new HospitalRecordSystem();

        System.out.println("--- Add Patient Record ---");

        System.out.print("Enter Patient ID: ");
        int id = Integer.parseInt(sc.nextLine());

        System.out.print("Enter Patient Name: ");
        String name = sc.nextLine();

        System.out.print("Enter Age: ");
        int age = Integer.parseInt(sc.nextLine());

        System.out.print("Enter Disease / Problem: ");
        String disease = sc.nextLine();

        // Add patient
        hrs.addPatient(new Hospital(id, name, age, disease));
    }
}