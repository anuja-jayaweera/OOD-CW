import Exceptions.DuplicateIncidentException;
import Exceptions.FileOperationException;
import Exceptions.InvalidAnimalTypeException;
import Exceptions.InvalidCsvDataException;
import Exceptions.InvalidPriorityException;
import Exceptions.InvalidTeamException;
import Exceptions.MissingEquipmentException;
import Exceptions.MissingLocationException;
import Exceptions.RescueException;
import Exceptions.TeamUnavailableException;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ExceptionsTest {

    @Test
    void rescueExceptionIsACheckedExceptionSoCallersMustHandleIt() {
        assertTrue(Exception.class.isAssignableFrom(RescueException.class));
        assertFalse(RuntimeException.class.isAssignableFrom(RescueException.class));
    }

    @Test
    void rescueExceptionKeepsMessageAndCause() {
        IOException cause = new IOException("disk error");

        RescueException plain = new RescueException("plain");
        RescueException withCause = new RescueException("wrapped", cause);

        assertEquals("plain", plain.getMessage());
        assertNull(plain.getCause());
        assertEquals("wrapped", withCause.getMessage());
        assertSame(cause, withCause.getCause());
    }

    @Test
    void everyDomainExceptionIsARescueExceptionAndKeepsItsMessage() {
        List<RescueException> exceptions = List.of(
                new DuplicateIncidentException("m"),
                new InvalidAnimalTypeException("m"),
                new InvalidCsvDataException("m"),
                new InvalidPriorityException("m"),
                new InvalidTeamException("m"),
                new MissingEquipmentException("m"),
                new MissingLocationException("m"),
                new TeamUnavailableException("m"),
                new FileOperationException("m", new IOException("io")));

        for (RescueException e : exceptions) {
            assertEquals("m", e.getMessage(), e.getClass().getSimpleName());
        }
    }

    @Test
    void fileOperationExceptionWrapsTheUnderlyingIoException() {
        IOException cause = new IOException("cannot open");

        FileOperationException ex = new FileOperationException("Cannot read file: x.csv", cause);

        assertSame(cause, ex.getCause());
        assertEquals("Cannot read file: x.csv", ex.getMessage());
    }

    @Test
    void specificExceptionsCanBeCaughtAsRescueException() {
        // This is how Main handles every business-rule failure with a single catch block.
        assertThrows(RescueException.class, () -> {
            throw new TeamUnavailableException("Team T001 is not available");
        });
        assertThrows(RescueException.class, () -> {
            throw new MissingEquipmentException("missing net");
        });
        assertThrows(RescueException.class, () -> {
            throw new DuplicateIncidentException("duplicate");
        });
    }
}
