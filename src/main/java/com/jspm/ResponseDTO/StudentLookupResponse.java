
package com.jspm.ResponseDTO;

public class StudentLookupResponse {

    private String studentName;
    private String mobileNumber;
    private String department;
    private String studentClass;

    public StudentLookupResponse() {
    }

    public StudentLookupResponse(
        String studentName,
        String mobileNumber,
        String department,
        String studentClass
    ) {
        this.studentName = studentName;
        this.mobileNumber = mobileNumber;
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
