package com.jspm.ResponseDTO;

public class VerifiedStudentResponse {

    private String studentName;
    private String mobileNumber;
    private String email;
    private String department;
    private String studentClass;

    public VerifiedStudentResponse(
        String studentName,
        String mobileNumber,
        String email,
        String department,
        String studentClass
    ) {
        this.studentName = studentName;
        this.mobileNumber = mobileNumber;
        this.email = email;
        this.department = department;
        this.studentClass = studentClass;
    }

    public String getStudentName() { return studentName; }
    public String getMobileNumber() { return mobileNumber; }
    public String getEmail() { return email; }
    public String getDepartment() { return department; }
    public String getStudentClass() { return studentClass; }
}