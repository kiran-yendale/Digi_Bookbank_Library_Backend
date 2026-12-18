
package com.jspm.Service;

import com.jspm.RequestDTO.KioskRegistrationRequestDTO;
import com.jspm.ResponseDTO.KioskCodeResponseDTO;
import com.jspm.ResponseDTO.KioskDeviceResponseDTO;

public interface KioskRegistrationService {

    KioskCodeResponseDTO generateRegistrationCode(String librarian);

    KioskDeviceResponseDTO registerDevice(
            KioskRegistrationRequestDTO request);
}
