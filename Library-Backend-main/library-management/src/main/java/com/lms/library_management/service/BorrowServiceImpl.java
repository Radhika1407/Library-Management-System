package com.lms.library_management.service;

import com.lms.library_management.dto.*;
import com.lms.library_management.entity.Book;
import com.lms.library_management.entity.Borrow;
import com.lms.library_management.entity.Payment;
import com.lms.library_management.exception.CustomException;
import com.lms.library_management.repository.BookRepository;
import com.lms.library_management.repository.BorrowRepository;
import com.lms.library_management.repository.PaymentRepository;
import com.lms.library_management.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Service
public class BorrowServiceImpl implements BorrowService {

    static final int BORROW_PERIOD_DAYS = 14;
    static final double FINE_PER_DAY = 5.0;

    private final BorrowRepository borrowRepository;
    private final BookRepository bookRepository;
    private final PaymentRepository paymentRepository;
    private final UserRepository userRepository;
    private final ReservationService reservationService;

    public BorrowServiceImpl(BorrowRepository borrowRepository, BookRepository bookRepository,
                             PaymentRepository paymentRepository, UserRepository userRepository,
                             ReservationService reservationService)
    {
        this.borrowRepository=borrowRepository;
        this.bookRepository=bookRepository;
        this.paymentRepository=paymentRepository;
        this.userRepository=userRepository;
        this.reservationService = reservationService;
    }

    @Override
    @Transactional
    public Borrow borrowBook(BorrowDTO dto)
    {
        if (dto.getBookId() == null || dto.getUserName() == null || dto.getUserName().isBlank()) {
            throw new CustomException("Book and user are required");
        }

        userRepository.findByUsernameForUpdate(dto.getUserName())
                .orElseThrow(() -> new CustomException("User not found"));

        Book book = bookRepository.findByIdForUpdate(dto.getBookId())
                .orElseThrow(() -> new CustomException("Book not found"));

        if (!book.isActive()) {
            throw new CustomException("This book is not available");
        }

        List<Borrow> borrows = borrowRepository.findByUsername(dto.getUserName());

        boolean hasUnpaidFine = borrows.stream()
                .anyMatch(b -> b.getFineAmount() > 0 && !b.isFinePaid());

        if (hasUnpaidFine) {
            throw new CustomException("Please pay your pending fine first");
        }


        if(borrowRepository.existsByUsernameAndBookAndReturnedFalse(dto.getUserName(),book))
        {
            throw new CustomException("You alredy borrowed this book");
        }

        int baseLimit = 3;

        List<String> topUsers = getTopUsersLastYear();

        if (topUsers.contains(dto.getUserName())) {
            baseLimit += 3; // bonus
        }


        long activeBorrows=borrowRepository.countByUsernameAndReturnedFalse(dto.getUserName());

        if (activeBorrows >= baseLimit) {
            throw new CustomException("Borrow limit exceeded (Max " + baseLimit + " books)");
        }

        if (book.getAvailableCopies() <= 0) {
            throw new CustomException("No copies available");
        }

        book.setAvailableCopies(book.getAvailableCopies()-1);
        bookRepository.save(book);

        Borrow borrow=new Borrow();
        borrow.setBook(book);
        borrow.setUsername(dto.getUserName());
        borrow.setBorrowDate(LocalDate.now());
        borrow.setDueDate(LocalDate.now().plusDays(BORROW_PERIOD_DAYS));
        borrow.setFineAmount(0);
        borrow.setReturned(false);
        borrow.setFinePaid(false);

        System.out.println("Top Users: " + topUsers);
        System.out.println("Current User: " + dto.getUserName());
        System.out.println("Borrow Limit: " + baseLimit);
        return borrowRepository.save(borrow);
    }

    @Override
    @Transactional(noRollbackFor = CustomException.class)
    public Borrow returnBook(Long borrowId, String username) {

        Borrow borrow = borrowRepository.findByIdForUpdate(borrowId)
                .orElseThrow(() -> new CustomException("Borrow not found"));

        if (!borrow.getUsername().equals(username)) {
            throw new CustomException("You can only return your own borrow records");
        }

        if (borrow.isReturned()) {
            throw new CustomException("Book already returned");
        }

        LocalDate today = LocalDate.now();
        if (borrow.getDueDate() == null) {
            throw new CustomException("Borrow record has no due date");
        }

        if (!borrow.isFinePaid()) {
            long daysLate = Math.max(0, java.time.temporal.ChronoUnit.DAYS
                    .between(borrow.getDueDate(), today));
            if (daysLate > 0) {
                double calculatedFine = daysLate * FINE_PER_DAY;
                if (Double.compare(borrow.getFineAmount(), calculatedFine) != 0) {
                    borrow.setFineAmount(calculatedFine);
                    borrowRepository.save(borrow);
                }
                throw new CustomException(
                        "Fine of Rs." + calculatedFine + " is pending. Please pay fine first, then return."
                );
            }
            if (borrow.getFineAmount() > 0) {
                throw new CustomException(
                        "Fine of Rs." + borrow.getFineAmount() + " is pending. Please pay fine first."
                );
            }
        }

        Book book = bookRepository.findByIdForUpdate(borrow.getBook().getId())
                .orElseThrow(() -> new CustomException("Book not found"));
        if (book.getAvailableCopies() >= book.getTotalCopies()) {
            throw new CustomException("Book availability is already at its maximum");
        }
        book.setAvailableCopies(book.getAvailableCopies() + 1);
        bookRepository.save(book);

        borrow.setReturned(true);
        borrow.setReturnDate(today);

        borrowRepository.save(borrow);

        reservationService.processQueue(book.getId());

        return borrow;
    }

    @Override
    public List<Borrow> getUserBorrowedBooks(String username) {
        return borrowRepository.findByUsernameAndReturnedFalse(username);
    }

    @Override
    public List<Borrow> getOverdueBooks() {
        return borrowRepository.findByDueDateBeforeAndReturnedFalse(LocalDate.now());
    }

    @Override
    public double getTotalFine(String username) {
        List<Borrow> borrows = borrowRepository.findByUsername(username);

        return borrows.stream()
                .mapToDouble(Borrow::getFineAmount)
                .sum();
    }

    @Override
    public long getActiveBorrows()
    {
        return borrowRepository.countByReturnedFalse();
    }

    @Override
    public long getOverdueCount() {
        return borrowRepository.countByDueDateBeforeAndReturnedFalse(LocalDate.now());
    }

    @Override
    public double getTotalRevenue() {
        return borrowRepository.findAll()
                .stream()
                .filter(Borrow::isFinePaid)
                .mapToDouble(Borrow::getFineAmount)
                .sum();
    }

    @Override
    public List<BorrowResponseDTO> getBorrowHistory(String username) {

        List<Borrow> borrows = borrowRepository.findByUsername(username);

        return borrows.stream().map(b -> {
            BorrowResponseDTO dto = new BorrowResponseDTO();
            dto.setBookTitle(b.getBook().getTitle());
            dto.setUsername(b.getUsername());
            dto.setBorrowDate(b.getBorrowDate().toString());
            dto.setDueDate(b.getDueDate().toString());
            dto.setReturned(b.isReturned());
            dto.setFineAmount(b.getFineAmount());
            dto.setFineStatus(b.getFineStatus());
            return dto;
        }).toList();
    }


    @Override
    public List<TopReaderDTO> getTopReaders(int year) {

        List<Object[]> results = borrowRepository.getTopReadersByYear(year);

        List<TopReaderDTO> list = new ArrayList<>();

        int rank = 1;

        for (Object[] row : results) {

            String username = (String) row[0];
            long count = (long) row[1];

            TopReaderDTO dto = new TopReaderDTO();
            dto.setUsername(username);
            dto.setTotalBooks(count);
            dto.setRank(rank++);

            //Badge Logic
            if (count >= 40) {
                dto.setBadge("Elite Reader");
            } else if (count >= 20) {
                dto.setBadge("Active Reader");
            } else {
                dto.setBadge("Normal Reader");
            }

            list.add(dto);
        }

        return list;
    }

    @Override
    public List<TopBookDTO> getMostBorrowedBooks(int year) {

        List<Object[]> results = borrowRepository.getMostBorrowedBooksByYear(year);

        List<TopBookDTO> list = new ArrayList<>();
        results.stream().limit(10);
        int rank = 1;

        for (Object[] row : results) {

            String title = (String) row[0];
            long count = ((Number) row[1]).longValue();

            TopBookDTO dto = new TopBookDTO();
            dto.setTitle(title);
            dto.setTotalBorrows(count);
            dto.setRank(rank++);

            list.add(dto);
        }

        return list;
    }

    public List<String> getTopUsersLastYear() {

        int year = LocalDate.now().getYear() - 1;

        List<Object[]> results = borrowRepository.getTopReadersByYear(year);

        List<String> topUsers = new ArrayList<>();

        for (int i = 0; i < results.size() && i < 10; i++) {
            topUsers.add((String) results.get(i)[0]);
        }

        return topUsers;
    }



    @Override
    public List<OverdueDTO> getOverdueDetails(String username, String book, String sortBy) {

        List<Borrow> borrows = borrowRepository
                .findByDueDateBeforeAndReturnedFalse(LocalDate.now());

        List<OverdueDTO> list = new ArrayList<>();

        for (Borrow b : borrows) {

            // 🔍 FILTER BY USERNAME
            if (username != null && !b.getUsername().equalsIgnoreCase(username)) {
                continue;
            }

            // 🔍 FILTER BY BOOK
            if (book != null && !b.getBook().getTitle().toLowerCase().contains(book.toLowerCase())) {
                continue;
            }

            long daysLate = java.time.temporal.ChronoUnit.DAYS
                    .between(b.getDueDate(), LocalDate.now());

            double fine = daysLate * 5;

            OverdueDTO dto = new OverdueDTO();
            dto.setUsername(b.getUsername());
            dto.setBookTitle(b.getBook().getTitle());
            dto.setDueDate(b.getDueDate().toString());
            dto.setDaysLate(daysLate);
            dto.setFine(fine);

            list.add(dto);
        }

        // 🔥 SORTING
        if ("fine".equalsIgnoreCase(sortBy)) {
            list.sort((a, b) -> Double.compare(b.getFine(), a.getFine()));
        }

        if ("days".equalsIgnoreCase(sortBy)) {
            list.sort((a, b) -> Long.compare(b.getDaysLate(), a.getDaysLate()));
        }

        return list;
    }


    @Override
    @Transactional
    public Borrow payFine(Long borrowId) {

        Borrow borrow = borrowRepository.findByIdForUpdate(borrowId)
                .orElseThrow(() -> new CustomException("Borrow not found"));

        if (borrow.isFinePaid()) {
            throw new CustomException("Fine already paid");
        }

        if (borrow.getDueDate() != null && borrow.getDueDate().isBefore(LocalDate.now())) {
            long daysLate = java.time.temporal.ChronoUnit.DAYS
                    .between(borrow.getDueDate(), LocalDate.now());
            borrow.setFineAmount(daysLate * FINE_PER_DAY);
        }

        if (borrow.getFineAmount() <= 0) {
            throw new CustomException("No fine to pay");
        }

        if (paymentRepository.findByBorrowId(borrowId).isPresent()) {
            throw new CustomException("Payment already recorded for this borrow");
        }

        borrow.setFinePaid(true);
        Borrow paidBorrow = borrowRepository.save(borrow);

        Payment payment = new Payment();
        payment.setBorrow(paidBorrow);
        payment.setUsername(paidBorrow.getUsername());
        payment.setAmount(paidBorrow.getFineAmount());
        payment.setPaymentMethod("CASH");
        payment.setPaymentStatus("RECORDED");
        payment.setPaymentDate(LocalDate.now());
        paymentRepository.save(payment);

        return paidBorrow;
    }
}

