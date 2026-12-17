
package com.jspm.Service;

import org.springframework.web.multipart.MultipartFile;

import com.jspm.ResponseDTO.ExcelImportResponseDTO;

public interface StudentService {

    ExcelImportResponseDTO importStudentsFromExcel(
            MultipartFile file
    );
}
