
package com.jspm.Repository;

import com.jspm.Entity.KioskRegistrationCode;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.time.LocalDateTime;

@Repository
public interface KioskRegistrationCodeRepository
        extends JpaRepository<KioskRegistrationCode, Long> {

    @Modifying
    @Query("UPDATE KioskRegistrationCode c SET c.used = true " +
           "WHERE c.codeHash = :hash " +
           "AND c.used = false AND c.expiresAt > :now")
    int consumeValidCode(
        @Param("hash") String hash,
        @Param("now") LocalDateTime now
    );
}
