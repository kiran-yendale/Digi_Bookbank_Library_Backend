
package com.jspm.ResponseDTO;

public class VerifiedStudentResponse {

    private String studentName;
    private String mobileNumber;
    private String email;
    private String department;
    private String studentClass;

    public VerifiedStudentResponse() {
    }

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

    public String getStudentName() {
        return studentName;
    }

    public void setStudentName(String studentName) {
        this.studentName = studentName;
    }

    public String getMobileNumber() {
        return mobileNumber;
    }

    public void setMobileNumber(String mobileNumber) {
        this.mobileNumber = mobileNumber;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getDepartment() {
        return department;
    }

    public void setDepartment(String department) {
        this.department = department;
    }

    public String getStudentClass() {
        return studentClass;
    }

    public void setStudentClass(String studentClass) {
        this.studentClass = studentClass;
    }
}
