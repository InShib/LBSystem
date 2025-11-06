import java.io.*;
import java.nio.file.*;
import java.text.*;
import java.util.*;

/*
 Single-file Library Management System (console-based)
 Save as: LibraryApp.java
 Compile: javac LibraryApp.java
 Run:     java LibraryApp

 This implements the same features as your C++ program (file-based storage).
 Data files (created automatically if missing):
  - books.txt
  - members.txt
  - transactions.txt
*/

public class LibraryApp {
    // ------------ Helper classes (all in this single file) ------------
    static class Utils {
        static final String BOOKS_FILE = "books.txt";
        static final String MEMBERS_FILE = "members.txt";
        static final String TRANSACTIONS_FILE = "transactions.txt";

        static String[] split(String line) {
            // split preserving empty strings; trim each part
            String[] parts = line.split("\\|", -1);
            for (int i = 0; i < parts.length; i++) parts[i] = parts[i].trim();
            return parts;
        }

        static String today() {
            return new SimpleDateFormat("yyyy-MM-dd").format(new Date());
        }

        static int daysBetween(String d1, String d2) {
            try {
                SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");
                Date dt1 = sdf.parse(d1);
                Date dt2 = sdf.parse(d2);
                long diff = dt2.getTime() - dt1.getTime();
                return (int) (diff / (1000L * 60 * 60 * 24));
            } catch (Exception e) {
                return 0;
            }
        }

        static <T> List<T> loadData(String file, java.util.function.Function<String,T> deser) {
            List<T> out = new ArrayList<>();
            try (BufferedReader br = new BufferedReader(new FileReader(file))) {
                String line;
                while ((line = br.readLine()) != null) {
                    if (!line.trim().isEmpty()) {
                        T obj = deser.apply(line);
                        if (obj != null) out.add(obj);
                    }
                }
            } catch (FileNotFoundException e) {
                // file doesn't exist yet — caller will handle empty list
            } catch (IOException e) {
                System.out.println("Error reading " + file + ": " + e.getMessage());
            }
            return out;
        }

        static <T extends SerializableLine> void saveData(String file, List<T> list) {
            try (PrintWriter pw = new PrintWriter(new FileWriter(file, false))) {
                for (T t : list) pw.println(t.serialize());
            } catch (IOException e) {
                System.out.println("Error writing " + file + ": " + e.getMessage());
            }
        }

        static int nextId(String file) {
            int id = 0;
            try (BufferedReader br = new BufferedReader(new FileReader(file))) {
                String line;
                while ((line = br.readLine()) != null) {
                    line = line.trim();
                    if (line.isEmpty()) continue;
                    String[] p = split(line);
                    try { id = Math.max(id, Integer.parseInt(p[0])); } catch (Exception ignored) {}
                }
            } catch (FileNotFoundException e) {
                // start at 1
            } catch (IOException e) {
                System.out.println("Error reading " + file + ": " + e.getMessage());
            }
            return id + 1;
        }

        static void copyFile(String src, String dst) throws IOException {
            Files.copy(Paths.get(src), Paths.get(dst), StandardCopyOption.REPLACE_EXISTING);
        }
    }

    interface SerializableLine {
        String serialize();
    }

    static class Book implements SerializableLine {
        int id;
        String title, author, publisher;
        int total, available;

        Book(int id, String title, String author, String publisher, int total, int available) {
            this.id = id; this.title = title; this.author = author; this.publisher = publisher;
            this.total = total; this.available = available;
        }

        public String serialize() {
            return id + "|" + title + "|" + author + "|" + publisher + "|" + total + "|" + available;
        }

        static Book deserialize(String line) {
            String[] f = Utils.split(line);
            if (f.length < 6) return null;
            try {
                return new Book(Integer.parseInt(f[0]), f[1], f[2], f[3], Integer.parseInt(f[4]), Integer.parseInt(f[5]));
            } catch (Exception e) { return null; }
        }
    }

    static class Member implements SerializableLine {
        int id; String name, contact;
        Member(int id, String name, String contact) { this.id = id; this.name = name; this.contact = contact; }
        public String serialize() { return id + "|" + name + "|" + contact; }
        static Member deserialize(String line) {
            String[] f = Utils.split(line);
            if (f.length < 3) return null;
            try { return new Member(Integer.parseInt(f[0]), f[1], f[2]); } catch (Exception e) { return null; }
        }
    }

    static class Transaction implements SerializableLine {
        int id, bookId, memberId;
        String issueDate, dueDate, returnDate;
        double fine;
        String status;
        Transaction(int id,int bookId,int memberId,String issueDate,String dueDate,String returnDate,double fine,String status){
            this.id=id;this.bookId=bookId;this.memberId=memberId;this.issueDate=issueDate;this.dueDate=dueDate;
            this.returnDate=returnDate;this.fine=fine;this.status=status;
        }
        public String serialize() {
            return id + "|" + bookId + "|" + memberId + "|" + issueDate + "|" + dueDate + "|" + returnDate + "|" + fine + "|" + status;
        }
        static Transaction deserialize(String line) {
            String[] f = Utils.split(line);
            if (f.length < 8) return null;
            try {
                return new Transaction(Integer.parseInt(f[0]), Integer.parseInt(f[1]), Integer.parseInt(f[2]),
                        f[3], f[4], f[5], Double.parseDouble(f[6]), f[7]);
            } catch (Exception e) { return null; }
        }
    }

    // --------------- Core system ---------------
    static class LibrarySystem {
        Scanner sc;

        LibrarySystem(Scanner sc) { this.sc = sc; ensureFilesExist(); }

        void ensureFilesExist() {
            try {
                Files.createFile(Paths.get(Utils.BOOKS_FILE));
            } catch (FileAlreadyExistsException ignored) {}
            catch (IOException ignored) {}
            try {
                Files.createFile(Paths.get(Utils.MEMBERS_FILE));
            } catch (FileAlreadyExistsException ignored) {}
            catch (IOException ignored) {}
            try {
                Files.createFile(Paths.get(Utils.TRANSACTIONS_FILE));
            } catch (FileAlreadyExistsException ignored) {}
            catch (IOException ignored) {}
        }

        String readLine(String prompt) {
            System.out.print(prompt);
            String s = sc.nextLine();
            return s.trim();
        }

        int safeInt(String prompt) {
            while (true) {
                System.out.print(prompt);
                String s = sc.nextLine().trim();
                try { return Integer.parseInt(s); }
                catch (Exception e) { System.out.println("Invalid integer. Try again."); }
            }
        }

        void addBook() {
            List<Book> books = Utils.loadData(Utils.BOOKS_FILE, Book::deserialize);
            int id = Utils.nextId(Utils.BOOKS_FILE);
            String title = readLine("Enter title: ");
            String author = readLine("Enter author: ");
            String publisher = readLine("Enter publisher: ");
            int total = safeInt("Enter total copies: ");
            Book b = new Book(id, title, author, publisher, total, total);
            books.add(b);
            Utils.saveData(Utils.BOOKS_FILE, books);
            System.out.println("Book added!");
        }

        void addMember() {
            List<Member> members = Utils.loadData(Utils.MEMBERS_FILE, Member::deserialize);
            int id = Utils.nextId(Utils.MEMBERS_FILE);
            String name = readLine("Enter member name: ");
            String contact = readLine("Enter contact: ");
            members.add(new Member(id, name, contact));
            Utils.saveData(Utils.MEMBERS_FILE, members);
            System.out.println("Member added!");
        }

        void listBooks() {
            List<Book> books = Utils.loadData(Utils.BOOKS_FILE, Book::deserialize);
            System.out.println("\nID\tTitle\tAuthor\tAvailable\tTotal");
            for (Book b : books) {
                System.out.printf("%d\t%s\t%s\t%d\t%d\n", b.id, b.title, b.author, b.available, b.total);
            }
        }

        void listMembers() {
            List<Member> members = Utils.loadData(Utils.MEMBERS_FILE, Member::deserialize);
            System.out.println("\nID\tName\tContact");
            for (Member m : members) System.out.printf("%d\t%s\t%s\n", m.id, m.name, m.contact);
        }

        void issueBook() {
            List<Book> books = Utils.loadData(Utils.BOOKS_FILE, Book::deserialize);
            List<Member> members = Utils.loadData(Utils.MEMBERS_FILE, Member::deserialize);
            List<Transaction> trans = Utils.loadData(Utils.TRANSACTIONS_FILE, Transaction::deserialize);

            int bid = safeInt("Enter book ID: ");
            int mid = safeInt("Enter member ID: ");

            Book book = null; for (Book b : books) if (b.id == bid) { book = b; break; }
            Member member = null; for (Member m : members) if (m.id == mid) { member = m; break; }

            if (book == null || member == null) { System.out.println("Invalid IDs."); return; }
            if (book.available == 0) { System.out.println("No copies available."); return; }

            int tid = Utils.nextId(Utils.TRANSACTIONS_FILE);
            String issue = Utils.today();
            Calendar c = Calendar.getInstance(); c.add(Calendar.DAY_OF_MONTH, 14);
            String due = new SimpleDateFormat("yyyy-MM-dd").format(c.getTime());
            Transaction t = new Transaction(tid, bid, mid, issue, due, "", 0.0, "issued");
            trans.add(t);
            book.available--;
            Utils.saveData(Utils.BOOKS_FILE, books);
            Utils.saveData(Utils.TRANSACTIONS_FILE, trans);
            System.out.println("Book issued successfully! Transaction ID: " + tid);
        }

        void returnBook() {
            List<Book> books = Utils.loadData(Utils.BOOKS_FILE, Book::deserialize);
            List<Transaction> trans = Utils.loadData(Utils.TRANSACTIONS_FILE, Transaction::deserialize);

            int tid = safeInt("Enter transaction ID: ");
            for (Transaction t : trans) {
                if (t.id == tid && t.status.equals("issued")) {
                    t.returnDate = Utils.today();
                    int overdue = Utils.daysBetween(t.dueDate, t.returnDate);
                    t.fine = Math.max(0, overdue) * 2.0;
                    t.status = "returned";
                    for (Book b : books) if (b.id == t.bookId) { b.available++; break; }
                    Utils.saveData(Utils.BOOKS_FILE, books);
                    Utils.saveData(Utils.TRANSACTIONS_FILE, trans);
                    System.out.println("Book returned! Fine = " + t.fine);
                    return;
                }
            }
            System.out.println("Transaction not found or already returned.");
        }

        void listIssued() {
            List<Transaction> trans = Utils.loadData(Utils.TRANSACTIONS_FILE, Transaction::deserialize);
            System.out.println("\nID\tBookID\tMemberID\tIssue Date\tDue Date\tStatus");
            for (Transaction t : trans) {
                if ("issued".equals(t.status))
                    System.out.printf("%d\t%d\t%d\t%s\t%s\t%s\n", t.id, t.bookId, t.memberId, t.issueDate, t.dueDate, t.status);
            }
        }

        void listAllTransactions() {
            List<Transaction> trans = Utils.loadData(Utils.TRANSACTIONS_FILE, Transaction::deserialize);
            if (trans.isEmpty()) { System.out.println("\nNo transactions found."); return; }
            System.out.println("\n--- All Library Transactions ---");
            System.out.println("ID\tBookID\tMemberID\tIssue Date\tDue Date\tFine\tStatus");
            for (Transaction t : trans) {
                System.out.printf("%d\t%d\t%d\t%s\t%s\t%.2f\t%s\n", t.id, t.bookId, t.memberId, t.issueDate, t.dueDate, t.fine, t.status);
            }
        }

        void searchBook() {
            List<Book> books = Utils.loadData(Utils.BOOKS_FILE, Book::deserialize);
            String q = readLine("Enter search query (Title/Author): ").toLowerCase();
            List<Book> res = new ArrayList<>();
            for (Book b : books) {
                if (b.title.toLowerCase().contains(q) || b.author.toLowerCase().contains(q)) res.add(b);
            }
            if (res.isEmpty()) { System.out.println("No books matched your search."); return; }
            System.out.println("\n--- Book Search Results ---\nID\tTitle\tAuthor\tAvailable");
            for (Book b : res) System.out.printf("%d\t%s\t%s\t%d\n", b.id, b.title, b.author, b.available);
        }

        void searchMember() {
            List<Member> members = Utils.loadData(Utils.MEMBERS_FILE, Member::deserialize);
            String q = readLine("Enter member name search query: ").toLowerCase();
            List<Member> res = new ArrayList<>();
            for (Member m : members) if (m.name.toLowerCase().contains(q)) res.add(m);
            if (res.isEmpty()) { System.out.println("No members matched your search."); return; }
            System.out.println("\n--- Member Search Results ---\nID\tName\tContact");
            for (Member m : res) System.out.printf("%d\t%s\t%s\n", m.id, m.name, m.contact);
        }

        // 11. Overdue
        void findOverdueBooks() {
            List<Transaction> trans = Utils.loadData(Utils.TRANSACTIONS_FILE, Transaction::deserialize);
            String today = Utils.today();
            boolean found = false;
            System.out.println("\n--- Overdue Books ---\nID\tBookID\tMemberID\tDue Date\tDays Overdue");
            for (Transaction t : trans) {
                if ("issued".equals(t.status)) {
                    int overdue = Utils.daysBetween(t.dueDate, today);
                    if (overdue > 0) {
                        System.out.printf("%d\t%d\t%d\t%s\t%d\n", t.id, t.bookId, t.memberId, t.dueDate, overdue);
                        found = true;
                    }
                }
            }
            if (!found) System.out.println("No books are currently overdue.");
        }

        // 12. Delete Book
        void deleteBook() {
            List<Book> books = Utils.loadData(Utils.BOOKS_FILE, Book::deserialize);
            int bid = safeInt("Enter Book ID to delete: ");
            Book found = null;
            for (Book b : books) if (b.id == bid) { found = b; break; }
            if (found == null) { System.out.println("Book ID not found."); return; }
            if (found.available < found.total) { System.out.println("Cannot delete: some copies are currently issued."); return; }
            books.remove(found);
            Utils.saveData(Utils.BOOKS_FILE, books);
            System.out.println("Book deleted successfully.");
        }

        // 13. Delete Member
        void deleteMember() {
            List<Member> members = Utils.loadData(Utils.MEMBERS_FILE, Member::deserialize);
            List<Transaction> trans = Utils.loadData(Utils.TRANSACTIONS_FILE, Transaction::deserialize);
            int mid = safeInt("Enter Member ID to delete: ");
            Member found = null;
            for (Member m : members) if (m.id == mid) { found = m; break; }
            if (found == null) { System.out.println("Member ID not found."); return; }
            boolean hasIssued = false;
            for (Transaction t : trans) if (t.memberId == mid && "issued".equals(t.status)) { hasIssued = true; break; }
            if (hasIssued) { System.out.println("Cannot delete: Member has unreturned books."); return; }
            members.remove(found);
            Utils.saveData(Utils.MEMBERS_FILE, members);
            System.out.println("Member deleted successfully.");
        }

        // 14. Edit Book Details
        void editBookDetails() {
            List<Book> books = Utils.loadData(Utils.BOOKS_FILE, Book::deserialize);
            int bid = safeInt("Enter Book ID to edit: ");
            Book b = null; for (Book x : books) if (x.id == bid) { b = x; break; }
            if (b == null) { System.out.println("Book ID not found."); return; }
            System.out.println("Current Title: " + b.title);
            String newTitle = readLine("Enter new Title (or press Enter to keep): ");
            if (!newTitle.isEmpty()) b.title = newTitle;
            System.out.println("Current Total Copies: " + b.total);
            String changeStr = readLine("Enter change in total copies (e.g., 5 or -2) or press Enter to skip: ");
            if (!changeStr.isEmpty()) {
                try {
                    int change = Integer.parseInt(changeStr);
                    int newTotal = b.total + change;
                    int issuedCopies = b.total - b.available;
                    if (newTotal < issuedCopies || newTotal < 0) {
                        System.out.println("Invalid change. Total cannot be less than issued copies.");
                    } else {
                        b.total = newTotal;
                        b.available += change;
                        System.out.println("Copies updated.");
                    }
                } catch (Exception e) {
                    System.out.println("Invalid number entered.");
                }
            }
            Utils.saveData(Utils.BOOKS_FILE, books);
            System.out.println("Book details updated.");
        }

        // 15. Edit Member Contact
        void editMemberContact() {
            List<Member> members = Utils.loadData(Utils.MEMBERS_FILE, Member::deserialize);
            int mid = safeInt("Enter Member ID to edit: ");
            Member m = null; for (Member x : members) if (x.id == mid) { m = x; break; }
            if (m == null) { System.out.println("Member ID not found."); return; }
            System.out.println("Current Name: " + m.name);
            String newName = readLine("Enter new Name (or press Enter to keep): ");
            if (!newName.isEmpty()) m.name = newName;
            System.out.println("Current Contact: " + m.contact);
            String newContact = readLine("Enter new Contact (or press Enter to keep): ");
            if (!newContact.isEmpty()) m.contact = newContact;
            Utils.saveData(Utils.MEMBERS_FILE, members);
            System.out.println("Member contact updated.");
        }

        // 16. Generate Fine Report
        void generateFineReport() {
            List<Transaction> trans = Utils.loadData(Utils.TRANSACTIONS_FILE, Transaction::deserialize);
            boolean found = false;
            System.out.println("\n--- Fine Report (Non-Zero Fines) ---\nTID\tBookID\tMemberID\tFine Amount\tStatus");
            for (Transaction t : trans) {
                if (t.fine > 0) {
                    System.out.printf("%d\t%d\t%d\t%.2f\t\t%s\n", t.id, t.bookId, t.memberId, t.fine, t.status);
                    found = true;
                }
            }
            if (!found) System.out.println("No outstanding or paid fines found.");
        }

        // 17. Pay Fine
        void payFine() {
            List<Transaction> trans = Utils.loadData(Utils.TRANSACTIONS_FILE, Transaction::deserialize);
            int tid = safeInt("Enter transaction ID to pay fine for: ");
            for (Transaction t : trans) {
                if (t.id == tid && t.fine > 0) {
                    System.out.println("Fine amount for TID " + tid + " is: " + t.fine);
                    String confirm = readLine("Type 'pay' to pay now: ");
                    if ("pay".equalsIgnoreCase(confirm)) {
                        t.fine = 0.0;
                        Utils.saveData(Utils.TRANSACTIONS_FILE, trans);
                        System.out.println("Fine paid and reset to 0.");
                    } else System.out.println("Payment cancelled.");
                    return;
                }
            }
            System.out.println("Transaction ID not found or fine is already zero.");
        }

        // 18. Book Count Statistics
        void bookCountStatistics() {
            List<Book> books = Utils.loadData(Utils.BOOKS_FILE, Book::deserialize);
            int totalBooks = books.size();
            int totalCopies = 0, totalAvailable = 0;
            for (Book b : books) { totalCopies += b.total; totalAvailable += b.available; }
            System.out.println("\n--- Library Statistics ---");
            System.out.println("Total Unique Books:\t" + totalBooks);
            System.out.println("Total Library Copies:\t" + totalCopies);
            System.out.println("Copies Currently Available:\t" + totalAvailable);
            System.out.println("Copies Currently Issued:\t" + (totalCopies - totalAvailable));
        }

        // 19. Find Member's Issued Books
        void findMembersIssuedBooks() {
            List<Transaction> trans = Utils.loadData(Utils.TRANSACTIONS_FILE, Transaction::deserialize);
            int mid = safeInt("Enter Member ID to view issued books: ");
            boolean found = false;
            System.out.println("\n--- Books Issued to Member " + mid + " ---\nTID\tBookID\tIssue Date\tDue Date");
            for (Transaction t : trans) {
                if (t.memberId == mid && "issued".equals(t.status)) {
                    System.out.printf("%d\t%d\t%s\t%s\n", t.id, t.bookId, t.issueDate, t.dueDate);
                    found = true;
                }
            }
            if (!found) System.out.println("Member " + mid + " has no currently issued books.");
        }

        // 20. Save All Data (Backup)
        void saveAllData() {
            String date = Utils.today();
            String bkpBooks = "books_backup_" + date + ".txt";
            String bkpMembers = "members_backup_" + date + ".txt";
            String bkpTrans = "transactions_backup_" + date + ".txt";
            try {
                Utils.copyFile(Utils.BOOKS_FILE, bkpBooks);
                Utils.copyFile(Utils.MEMBERS_FILE, bkpMembers);
                Utils.copyFile(Utils.TRANSACTIONS_FILE, bkpTrans);
                System.out.println("Backup created successfully!");
                System.out.println("Files: " + bkpBooks + ", " + bkpMembers + ", " + bkpTrans);
            } catch (IOException e) {
                System.out.println("Backup failed: " + e.getMessage());
            }
        }

        void menu() {
            System.out.println("\n--- Library Management System ---");
            System.out.println("1. Add Book\t\t6. Return Book");
            System.out.println("2. Add Member\t\t7. List Issued Books");
            System.out.println("3. List Books\t\t8. List All Transactions");
            System.out.println("4. List Members\t\t9. Search Book");
            System.out.println("5. Issue Book\t\t10. Search Member");
            System.out.println("--------------------------------------------");
            System.out.println("11. Find Overdue\t16. Generate Fine Report");
            System.out.println("12. Delete Book\t\t17. Pay Fine");
            System.out.println("13. Delete Member\t18. Book Statistics");
            System.out.println("14. Edit Book\t\t19. Find Member's Books");
            System.out.println("15. Edit Member Contact\t20. Save All Data (Backup)");
            System.out.println("0. Exit");
        }

        void run() {
            while (true) {
                menu();
                int ch = safeInt("Enter choice: ");
                switch (ch) {
                    case 1 -> addBook();
                    case 2 -> addMember();
                    case 3 -> listBooks();
                    case 4 -> listMembers();
                    case 5 -> issueBook();
                    case 6 -> returnBook();
                    case 7 -> listIssued();
                    case 8 -> listAllTransactions();
                    case 9 -> searchBook();
                    case 10 -> searchMember();
                    case 11 -> findOverdueBooks();
                    case 12 -> deleteBook();
                    case 13 -> deleteMember();
                    case 14 -> editBookDetails();
                    case 15 -> editMemberContact();
                    case 16 -> generateFineReport();
                    case 17 -> payFine();
                    case 18 -> bookCountStatistics();
                    case 19 -> findMembersIssuedBooks();
                    case 20 -> saveAllData();
                    case 0 -> { System.out.println("Exiting..."); return; }
                    default -> System.out.println("Invalid choice!");
                }
            }
        }
    }

    // ---------------- main ----------------
    public static void main(String[] args) {
        // Ensure we use a single Scanner on System.in
        Scanner sc = new Scanner(System.in);
        LibrarySystem lib = new LibrarySystem(sc);
        lib.run();
        sc.close();
    }
}
