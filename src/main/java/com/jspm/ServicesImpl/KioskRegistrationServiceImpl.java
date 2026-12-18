
package com.jspm.ServicesImpl;

import com.jspm.Entity.KioskDevice;
import com.jspm.Entity.KioskRegistrationCode;

import com.jspm.Repository.KioskDeviceRepository;
import com.jspm.Repository.KioskRegistrationCodeRepository;

import com.jspm.RequestDTO.KioskRegistrationRequestDTO;

import com.jspm.ResponseDTO.KioskCodeResponseDTO;
import com.jspm.ResponseDTO.KioskDeviceResponseDTO;

import com.jspm.Service.KioskRegistrationService;
import com.jspm.Util.KioskSecretUtil;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

@Service
public class KioskRegistrationServiceImpl
        implements KioskRegistrationService {

    private final KioskRegistrationCodeRepository codeRepository;
    private final KioskDeviceRepository deviceRepository;

    public KioskRegistrationServiceImpl(
            KioskRegistrationCodeRepository codeRepository,
            KioskDeviceRepository deviceRepository) {

        this.codeRepository = codeRepository;
        this.deviceRepository = deviceRepository;
    }

    // Generate code for librarian
    @Override
    public KioskCodeResponseDTO generateRegistrationCode(
            String librarian) {

        String code = KioskSecretUtil.generateRegistrationCode();

        KioskRegistrationCode registrationCode =
                new KioskRegistrationCode();

        registrationCode.setCodeHash(
                KioskSecretUtil.hash(code));

        registrationCode.setCreatedAt(LocalDateTime.now());

        registrationCode.setExpiresAt(
                LocalDateTime.now().plusMinutes(5));

        registrationCode.setUsed(false);
        registrationCode.setCreatedBy(librarian);

        codeRepository.save(registrationCode);

        return new KioskCodeResponseDTO(
                code,
                "Kiosk registration code generated successfully",
                5
        );
    }

    // Register laptop as kiosk
    @Override
    @Transactional
    public KioskDeviceResponseDTO registerDevice(
            KioskRegistrationRequestDTO request) {

        if (request.getRegistrationCode() == null ||
                request.getRegistrationCode().isBlank()) {
            throw new IllegalArgumentException(
                    "Registration code is required");
        }

        if (request.getDeviceName() == null ||
                request.getDeviceName().isBlank()) {
            throw new IllegalArgumentException(
                    "Device name is required");
        }

        String codeHash = KioskSecretUtil.hash(
                request.getRegistrationCode().trim());

        int updated = codeRepository.consumeValidCode(
                codeHash, LocalDateTime.now());

        if (updated == 0) {
            throw new IllegalArgumentException(
                    "Invalid, expired or already used registration code");
        }

        String deviceId = UUID.randomUUID().toString();

        String deviceCredential =
                KioskSecretUtil.generateDeviceCredential();

        KioskDevice device = new KioskDevice();

        device.setDeviceId(deviceId);
        device.setDeviceName(request.getDeviceName().trim());
        device.setLocation(request.getLocation());
        device.setCredentialHash(
                KioskSecretUtil.hash(deviceCredential));

        device.setStatus("ACTIVE");
        device.setRegisteredAt(LocalDateTime.now());
        device.setLastActiveAt(LocalDateTime.now());

        deviceRepository.save(device);

        return new KioskDeviceResponseDTO(
                deviceId,
                device.getDeviceName(),
                "ACTIVE",
                deviceCredential,
                "Laptop registered successfully as a kiosk"
        );
    }
}
