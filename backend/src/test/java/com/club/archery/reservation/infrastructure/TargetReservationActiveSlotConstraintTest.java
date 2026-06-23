package com.club.archery.reservation.infrastructure;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.sql.Connection;
import java.sql.Date;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class TargetReservationActiveSlotConstraintTest {

    private static final String JDBC_URL = "jdbc:h2:mem:reservation-active-slot;MODE=MySQL;DB_CLOSE_DELAY=-1";

    private Connection connection;

    @BeforeEach
    void setUp() throws SQLException {
        connection = DriverManager.getConnection(JDBC_URL);
        try (Statement statement = connection.createStatement()) {
            statement.execute("DROP TABLE IF EXISTS target_reservations");
            statement.execute("""
                    CREATE TABLE target_reservations (
                        id BIGINT NOT NULL AUTO_INCREMENT,
                        target_id BIGINT NOT NULL,
                        member_id BIGINT NOT NULL,
                        reservation_date DATE NOT NULL,
                        time_slot VARCHAR(32) NOT NULL,
                        status VARCHAR(32) NOT NULL,
                        active_reservation_blocker TINYINT GENERATED ALWAYS AS (
                            CASE
                                WHEN status IN ('PENDING', 'APPROVED') THEN 1
                                ELSE NULL
                            END
                        ),
                        PRIMARY KEY (id)
                    )
                    """);
            statement.execute("""
                    CREATE UNIQUE INDEX uk_target_reservations_active_slot
                    ON target_reservations (target_id, reservation_date, time_slot, active_reservation_blocker)
                    """);
        }
    }

    @AfterEach
    void tearDown() throws SQLException {
        if (connection != null) {
            connection.close();
        }
    }

    @Test
    void rejectedReservationShouldNotBlockRecreation() throws Exception {
        insertReservation("REJECTED");

        assertThatCode(() -> insertReservation("PENDING")).doesNotThrowAnyException();
    }

    @Test
    void cancelledReservationShouldNotBlockRecreation() throws Exception {
        insertReservation("CANCELLED");

        assertThatCode(() -> insertReservation("APPROVED")).doesNotThrowAnyException();
    }

    @Test
    void activeReservationShouldStillBlockDoubleBooking() throws Exception {
        insertReservation("PENDING");

        assertThatThrownBy(() -> insertReservation("APPROVED"))
                .isInstanceOf(SQLException.class);
    }

    private void insertReservation(String status) throws SQLException {
        try (var statement = connection.prepareStatement(
                """
                INSERT INTO target_reservations (target_id, member_id, reservation_date, time_slot, status)
                VALUES (?, ?, ?, ?, ?)
                """
        )) {
            statement.setLong(1, 1L);
            statement.setLong(2, 10L);
            statement.setDate(3, Date.valueOf(LocalDate.of(2026, 6, 24)));
            statement.setString(4, "MORNING");
            statement.setString(5, status);
            statement.executeUpdate();
        }
    }
}
