import java.io.*;
import java.nio.file.*;
import java.util.*;

public class LibraryManagement {
    private static final Scanner sc = new Scanner(System.in);

    private static int readNumber(String prompt) {
        while (true) {
            System.out.print(prompt);
            String input = sc.nextLine().trim();
            try {
                return Integer.parseInt(input);
            } catch (NumberFormatException e) {
                System.out.println("Please enter a valid number.");
            }
        }
    }

    private static int readId() {
        while (true) {
            int id = readNumber("Enter book ID: ");
            if (id > 0) {
                return id;
            }
            System.out.println("ID must be positive.");
        }
    }

    private static String readText(String prompt) {
        while (true) {
            System.out.print(prompt);
            String input = sc.nextLine().trim();
            if (!input.isEmpty() && !input.contains("|")) {
                return input;
            }
            System.out.println("Enter non-empty text without the | character.");
        }
    }

    private static void displayBooks(Collection<Book> books) {
        if (books.isEmpty()) {
            System.out.println("No books found.");
            return;
        }

        // Access Book objects using the parent type (polymorphism).
        for (LibraryItem item : books) {
            item.displayDetails();
        }
    }

    public static void main(String[] args) {
        Library library = new Library();

        try {
            library.load();

            while (true) {
                System.out.println("\n===== LIBRARY MANAGEMENT SYSTEM =====");
                System.out.println("1. Add book");
                System.out.println("2. Display all books");
                System.out.println("3. Search books");
                System.out.println("4. Issue book");
                System.out.println("5. Return book");
                System.out.println("6. Remove book");
                System.out.println("7. Exit");

                int choice = readNumber("Enter choice: ");

                switch (choice) {
                    case 1: {
                        int id = readId();

                        if (library.findBook(id) != null) {
                            System.out.println("Book ID already exists.");
                            break;
                        }

                        String title = readText("Enter book title: ");
                        String author = readText("Enter author name: ");

                        library.addBook(new Book(id, title, author, ""));
                        library.save();
                        System.out.println("Book added successfully.");
                        break;
                    }

                    case 2:
                        displayBooks(library.getAllBooks());
                        break;

                    case 3: {
                        String keyword = readText("Search by ID, title or author: ");
                        displayBooks(library.searchBooks(keyword));
                        break;
                    }

                    case 4: {
                        Book book = library.findBook(readId());

                        if (book == null) {
                            System.out.println("Book not found.");
                        } else if (book.isIssued()) {
                            System.out.println("Book is already issued.");
                        } else {
                            String student = readText("Enter student name: ");
                            book.issue(student);
                            library.save();
                            System.out.println("Book issued successfully.");
                        }
                        break;
                    }

                    case 5: {
                        Book book = library.findBook(readId());

                        if (book == null) {
                            System.out.println("Book not found.");
                        } else if (!book.isIssued()) {
                            System.out.println("Book is not issued.");
                        } else {
                            book.returnBook();
                            library.save();
                            System.out.println("Book returned successfully.");
                        }
                        break;
                    }

                    case 6: {
                        int id = readId();

                        if (library.removeBook(id)) {
                            library.save();
                            System.out.println("Book removed successfully.");
                        } else {
                            System.out.println("Book not found or currently issued.");
                        }
                        break;
                    }

                    case 7:
                        System.out.println("Thank you for using the library!");
                        return;

                    default:
                        System.out.println("Invalid choice. Enter 1 to 7.");
                }
            }
        } catch (IOException e) {
            System.out.println("File error: " + e.getMessage());
            System.out.println("Program stopped. Check the data file and permissions.");
        } catch (NoSuchElementException e) {
            System.out.println("\nInput closed. Program stopped.");
        } finally {
            sc.close();
        }
    }
}

// Abstraction: common properties of a library item.
abstract class LibraryItem {
    private final int id;
    private final String title;

    public LibraryItem(int id, String title) {
        this.id = id;
        this.title = title;
    }

    public int getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public abstract void displayDetails();
}

// Inheritance: Book inherits the common properties.
class Book extends LibraryItem {
    private final String author;
    private String borrower;

    public Book(int id, String title, String author, String borrower) {
        super(id, title);
        this.author = author;
        this.borrower = borrower;
    }

    public String getAuthor() {
        return author;
    }

    public String getBorrower() {
        return borrower;
    }

    public boolean isIssued() {
        return !borrower.isEmpty();
    }

    public void issue(String studentName) {
        borrower = studentName;
    }

    public void returnBook() {
        borrower = "";
    }

    // Polymorphism: overriding the abstract method.
    @Override
    public void displayDetails() {
        System.out.println("ID: " + getId()
                + " | Title: " + getTitle()
                + " | Author: " + author
                + " | Status: " + (isIssued()
                    ? "Issued to " + borrower : "Available"));
    }

    public String toFileRecord() {
        return getId() + "|" + getTitle() + "|" + author + "|" + borrower;
    }
}

// Manages the collection and saves/loads the data.
class Library {
    private final LinkedHashMap<Integer, Book> books = new LinkedHashMap<>();
    private final Path file = Paths.get("books.txt");

    public void load() throws IOException {
        if (Files.notExists(file)) {
            return;
        }

        try (BufferedReader reader = Files.newBufferedReader(file)) {
            String line;
            int lineNumber = 0;

            while ((line = reader.readLine()) != null) {
                lineNumber++;
                if (line.trim().isEmpty()) {
                    continue;
                }

                String[] data = line.split("\\|", -1);
                try {
                    if (data.length != 4) {
                        throw new IllegalArgumentException();
                    }

                    int id = Integer.parseInt(data[0]);
                    if (id <= 0 || books.containsKey(id)
                            || data[1].trim().isEmpty()
                            || data[2].trim().isEmpty()) {
                        throw new IllegalArgumentException();
                    }

                    books.put(id, new Book(id, data[1], data[2], data[3]));
                } catch (IllegalArgumentException e) {
                    throw new IOException("Invalid record in books.txt at line "
                            + lineNumber + ". Fix the file before continuing.", e);
                }
            }
        }
    }

    public void save() throws IOException {
        // Write to a temporary file first to avoid truncating existing data.
        Path temp = Files.createTempFile(file.toAbsolutePath().getParent(),
                "books-", ".tmp");

        try {
            try (BufferedWriter writer = Files.newBufferedWriter(temp)) {
                for (Book book : books.values()) {
                    writer.write(book.toFileRecord());
                    writer.newLine();
                }
            }

            try {
                Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING,
                        StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temp);
        }
    }

    public boolean addBook(Book book) {
        if (books.containsKey(book.getId())) {
            return false;
        }
        books.put(book.getId(), book);
        return true;
    }

    public Book findBook(int id) {
        return books.get(id);
    }

    public Collection<Book> getAllBooks() {
        return Collections.unmodifiableCollection(books.values());
    }

    // ArrayList stores matching search results.
    public ArrayList<Book> searchBooks(String keyword) {
        ArrayList<Book> results = new ArrayList<>();
        String query = keyword.toLowerCase(Locale.ROOT);

        for (Book book : books.values()) {
            if (String.valueOf(book.getId()).equals(query)
                    || book.getTitle().toLowerCase(Locale.ROOT).contains(query)
                    || book.getAuthor().toLowerCase(Locale.ROOT).contains(query)) {
                results.add(book);
            }
        }
        return results;
    }

    public boolean removeBook(int id) {
        Book book = findBook(id);
        if (book == null || book.isIssued()) {
            return false;
        }
        books.remove(id);
        return true;
    }
}