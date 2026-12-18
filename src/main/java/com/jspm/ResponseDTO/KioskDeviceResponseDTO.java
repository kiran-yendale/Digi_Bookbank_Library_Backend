
package com.jspm.ResponseDTO;

public class KioskDeviceResponseDTO {

    private String deviceId;
    private String deviceName;
    private String status;
    private String deviceCredential;
    private String message;

    public KioskDeviceResponseDTO(
            String deviceId,
            String deviceName,
            String status,
            String deviceCredential,
            String message) {
        this.deviceId = deviceId;
        this.deviceName = deviceName;
        this.status = status;
        this.deviceCredential = deviceCredential;
        this.message = message;
    }

    public String getDeviceId() { return deviceId; }
    public String getDeviceName() { return deviceName; }
    public String getStatus() { return status; }
    public String getDeviceCredential() {
        return deviceCredential;
    }
    public String getMessage() { return message; }
}
