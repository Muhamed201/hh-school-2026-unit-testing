package ru.hh.school.unittesting.homework;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class LibraryManagerTest {

    @Mock
    private NotificationService notificationService;

    @Mock
    private UserService userService;

    @InjectMocks
    private LibraryManager libraryManager;

    @BeforeEach
    void setUp() {
        libraryManager.addBook("book1", 2);
    }

    @Test
    void addBook_ShouldAddToInventory() {
        libraryManager.addBook("book2", 3);
        assertEquals(3, libraryManager.getAvailableCopies("book2"));

        libraryManager.addBook("book1", 1);
        assertEquals(3, libraryManager.getAvailableCopies("book1"));
    }


    @Test
    void borrowBook_ActiveUser_ShouldSucceed() {
        when(userService.isUserActive("user1")).thenReturn(true);

        boolean result = libraryManager.borrowBook("book1", "user1");

        assertTrue(result);
        assertEquals(1, libraryManager.getAvailableCopies("book1"));
        verify(notificationService).notifyUser("user1", "You have borrowed the book: book1");
    }

    @Test
    void borrowBook_InactiveUser_ShouldFail() {
        when(userService.isUserActive("user1")).thenReturn(false);

        boolean result = libraryManager.borrowBook("book1", "user1");

        assertFalse(result);
        assertEquals(2, libraryManager.getAvailableCopies("book1"));
        verify(notificationService).notifyUser("user1", "Your account is not active.");
    }

    @Test
    void borrowBook_NoCopies_ShouldFail() {
        when(userService.isUserActive("user1")).thenReturn(true);
        when(userService.isUserActive("user2")).thenReturn(true);

        libraryManager.borrowBook("book1", "user1");
        libraryManager.borrowBook("book1", "user1");

        boolean result = libraryManager.borrowBook("book1", "user2");

        assertFalse(result);
        assertEquals(0, libraryManager.getAvailableCopies("book1"));
        verify(notificationService, times(2)).notifyUser(anyString(), contains("borrowed"));
        verify(notificationService, never()).notifyUser(eq("user2"), anyString());
    }

    @Test
    void returnBook_CorrectUser_ShouldSucceed() {
        when(userService.isUserActive("user1")).thenReturn(true);
        libraryManager.borrowBook("book1", "user1");

        boolean result = libraryManager.returnBook("book1", "user1");

        assertTrue(result);
        assertEquals(2, libraryManager.getAvailableCopies("book1"));
        verify(notificationService).notifyUser("user1", "You have returned the book: book1");
    }

    @Test
    void returnBook_WrongUser_ShouldFail() {
        when(userService.isUserActive("user1")).thenReturn(true);
        libraryManager.borrowBook("book1", "user1");

        boolean result = libraryManager.returnBook("book1", "user2");

        assertFalse(result);
        assertEquals(1, libraryManager.getAvailableCopies("book1"));
        verify(notificationService, never()).notifyUser(eq("user2"), anyString());
    }

    @Test
    void returnBook_NotBorrowed_ShouldFail() {
        boolean result = libraryManager.returnBook("book1", "user1");

        assertFalse(result);
        assertEquals(2, libraryManager.getAvailableCopies("book1"));
        verify(notificationService, never()).notifyUser(anyString(), anyString());
    }


    @Test
    void getAvailableCopies_ShouldReturnCorrectCount() {
        assertEquals(2, libraryManager.getAvailableCopies("book1"));
        assertEquals(0, libraryManager.getAvailableCopies("unknown"));
    }


    @ParameterizedTest
    @CsvSource({
            "1, false, false, 0.50",
            "2, true, false, 1.50",
            "3, false, true, 1.20",
            "4, true, true, 2.40",
            "0, false, false, 0.00"
    })
    void calculateDynamicLateFee_ShouldReturnCorrectFee(int days, boolean bestseller, boolean premium, double expected) {
        assertEquals(expected, libraryManager.calculateDynamicLateFee(days, bestseller, premium));
    }

    @Test
    void calculateDynamicLateFee_NegativeDays_ShouldThrowException() {
        assertThrows(IllegalArgumentException.class,
                () -> libraryManager.calculateDynamicLateFee(-1, false, false));
    }
}