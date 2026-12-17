import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Queue;
import java.util.Scanner;

enum PatientType {
    NORMAL("一般門診", 1),
    EMERGENCY("急診優先", 10);

    private final String label;
    private final int priorityScore;

    PatientType(String label, int priorityScore) {
        this.label = label;
        this.priorityScore = priorityScore;
    }

    public String getLabel() {
        return label;
    }

    public int getPriorityScore() {
        return priorityScore;
    }
}

class Patient implements Comparable<Patient> {
    private final String ticketId;
    private final String name;
    private final String phone;
    private final PatientType type;
    private final LocalDateTime arrivalTime;

    public Patient(String ticketId, String name, String phone, PatientType type) {
        this.ticketId = ticketId;
        this.name = name;
        this.phone = phone;
        this.type = type;
        this.arrivalTime = LocalDateTime.now();
    }

    public String getTicketId() {
        return ticketId;
    }

    public String getName() {
        return name;
    }

    public String getPhone() {
        return phone;
    }

    public PatientType getType() {
        return type;
    }

    @Override
    public int compareTo(Patient other) {
        if (this.type.getPriorityScore() != other.type.getPriorityScore()) {
            return Integer.compare(other.type.getPriorityScore(), this.type.getPriorityScore());
        }
        return this.arrivalTime.compareTo(other.arrivalTime);
    }

    @Override
    public String toString() {
        return String.format("[%s] %s (%s) - 電話: %s", ticketId, name, type.getLabel(), phone);
    }
}

public class SmartClinicSystem {
    // 1. 一般門診佇列 (FIFO)
    private final Queue<Patient> normalQueue = new LinkedList<>();
    // 2. 急診優先佇列 (PriorityQueue)
    private final PriorityQueue<Patient> priorityQueue = new PriorityQueue<>();
    // 3. 病患查詢字典 (HashMap: 電話 -> 病患資料)
    private final Map<String, Patient> patientMap = new HashMap<>();

    private int normalSeq = 1;
    private int prioritySeq = 1;
    private Patient currentPatient = null;

    public void registerPatient(String name, String phone, PatientType type) {
        if (name.isEmpty() || phone.isEmpty()) {
            System.out.println(">> 姓名與電話不可為空白，掛號失敗！");
            return;
        }
        if (patientMap.containsKey(phone)) {
            Patient existing = patientMap.get(phone);
            System.out.println(">> 此電話已在候位中（號碼牌：" + existing.getTicketId() + "），請勿重複掛號！");
            return;
        }

        String ticketId = (type == PatientType.NORMAL)
                ? String.format("B%03d", normalSeq++)
                : String.format("A%03d", prioritySeq++);

        Patient patient = new Patient(ticketId, name, phone, type);
        if (type == PatientType.NORMAL) {
            normalQueue.offer(patient);
        } else {
            priorityQueue.offer(patient);
        }
        patientMap.put(phone, patient);

        System.out.println(">> 掛號成功！您的號碼牌為：" + ticketId + "（" + type.getLabel() + "）");
        System.out.println(">> 目前候位總人數：" + getTotalWaitingCount() + " 人");
    }

    public void callNextPatient() {
        Patient next = null;
        if (!priorityQueue.isEmpty()) {
            next = priorityQueue.poll();
        } else if (!normalQueue.isEmpty()) {
            next = normalQueue.poll();
        }

        if (next != null) {
            patientMap.remove(next.getPhone());
            currentPatient = next;
            System.out.println(">> 叫號成功！請 " + next.getTicketId() + " 號 " + next.getName() + " 進入診間。");
        } else {
            System.out.println(">> 目前沒有正在候位的病患。");
        }
    }

    public void searchByPhone(String phone) {
        if (phone.isEmpty()) {
            System.out.println(">> 請輸入有效的電話號碼！");
            return;
        }
        Patient found = patientMap.get(phone);
        if (found != null) {
            System.out.println(">> 查詢結果：" + found);
        } else {
            System.out.println(">> 查無此電話的候位紀錄。");
        }
    }

    public void cancelByPhone(String phone) {
        if (phone.isEmpty()) {
            System.out.println(">> 請輸入有效的電話號碼！");
            return;
        }
        Patient target = patientMap.remove(phone);
        if (target == null) {
            System.out.println(">> 找不到此電話的候位紀錄，無法取消。");
            return;
        }

        if (target.getType() == PatientType.NORMAL) {
            normalQueue.remove(target);
        } else {
            priorityQueue.remove(target);
        }
        System.out.println(">> 已取消 " + target.getTicketId() + " 號（" + target.getName() + "）的候位。");
    }

    public void showWaitingList() {
        System.out.println("\n==================== 目前候位清單 ====================");
        List<Patient> emergencyList = new ArrayList<>(priorityQueue);
        emergencyList.sort(Comparator.naturalOrder());

        System.out.println("【急診優先佇列 (" + emergencyList.size() + " 人)】");
        if (emergencyList.isEmpty()) {
            System.out.println("  （無）");
        } else {
            for (int i = 0; i < emergencyList.size(); i++) {
                System.out.println("  " + (i + 1) + ". " + emergencyList.get(i));
            }
        }

        List<Patient> normalList = new ArrayList<>(normalQueue);
        System.out.println("【一般門診佇列 (" + normalList.size() + " 人)】");
        if (normalList.isEmpty()) {
            System.out.println("  （無）");
        } else {
            for (int i = 0; i < normalList.size(); i++) {
                System.out.println("  " + (i + 1) + ". " + normalList.get(i));
            }
        }
        System.out.println("======================================================");
    }

    public int getTotalWaitingCount() {
        return priorityQueue.size() + normalQueue.size();
    }

    public void showStatus() {
        System.out.println("\n----------------------------------------------------");
        System.out.println("【門診叫號顯示看板】");
        if (currentPatient != null) {
            System.out.println(" >> 當前看診：" + currentPatient.getTicketId() + " 號 ("
                    + currentPatient.getType().getLabel() + ") - " + currentPatient.getName());
        } else {
            System.out.println(" >> 當前看診：尚無叫號");
        }
        int emergencyCount = priorityQueue.size();
        int normalCount = normalQueue.size();
        System.out.println(" >> 候位總人數：" + (emergencyCount + normalCount)
                + " 人（急診優先: " + emergencyCount + " 人 | 一般門診: " + normalCount + " 人）");
        System.out.println("----------------------------------------------------");
    }

    private static void setUtf8Output() {
        System.setOut(new PrintStream(System.out, true, StandardCharsets.UTF_8));
    }

    public static void main(String[] args) {
        setUtf8Output();
        SmartClinicSystem system = new SmartClinicSystem();
        Scanner scanner = new Scanner(System.in, StandardCharsets.UTF_8);
        boolean running = true;

        while (running) {
            system.showStatus();
            System.out.println("====================================================");
            System.out.println("        智慧醫療診所 現場掛號與叫號管理系統");
            System.out.println("====================================================");
            System.out.println(" [1] 病患現場掛號 / 取號（一般門診 / 急診優先）");
            System.out.println(" [2] 診間叫號（叫下一位病患進診間）");
            System.out.println(" [3] 查詢候位進度（輸入電話）");
            System.out.println(" [4] 取消掛號 / 退號處理（輸入電話）");
            System.out.println(" [5] 顯示目前完整候位清單");
            System.out.println(" [0] 離開系統");
            System.out.print("請選擇操作項目 (0-5): ");

            if (!scanner.hasNextLine()) {
                break;
            }
            String input = scanner.nextLine().trim();
            switch (input) {
                case "1" -> {
                    System.out.print("請輸入病患姓名: ");
                    String name = scanner.hasNextLine() ? scanner.nextLine().trim() : "";
                    System.out.print("請輸入聯絡電話: ");
                    String phone = scanner.hasNextLine() ? scanner.nextLine().trim() : "";
                    System.out.print("請選擇掛號類別 (1: 一般門診, 2: 急診優先): ");
                    String typeInput = scanner.hasNextLine() ? scanner.nextLine().trim() : "1";
                    PatientType type = "2".equals(typeInput) ? PatientType.EMERGENCY : PatientType.NORMAL;
                    system.registerPatient(name, phone, type);
                }
                case "2" -> system.callNextPatient();
                case "3" -> {
                    System.out.print("請輸入查詢電話: ");
                    String phone = scanner.hasNextLine() ? scanner.nextLine().trim() : "";
                    system.searchByPhone(phone);
                }
                case "4" -> {
                    System.out.print("請輸入要取消的電話: ");
                    String phone = scanner.hasNextLine() ? scanner.nextLine().trim() : "";
                    system.cancelByPhone(phone);
                }
                case "5" -> system.showWaitingList();
                case "0" -> running = false;
                default -> System.out.println(">> 輸入無效，請重新選擇！");
            }
        }

        scanner.close();
        System.out.println(">> 系統已關閉，祝您健康！");
    }
}