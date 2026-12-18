
package com.jspm.Repository;

import com.jspm.Entity.KioskDevice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface KioskDeviceRepository
        extends JpaRepository<KioskDevice, Long> {

    boolean existsByDeviceId(String deviceId);
}
