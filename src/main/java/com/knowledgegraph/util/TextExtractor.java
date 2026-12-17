package com.knowledgegraph.util;

import com.knowledgegraph.common.ResultCode;
import com.knowledgegraph.exception.BusinessException;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.extractor.XWPFWordExtractor;
import org.springframework.stereotype.Component;
@Component
public class TextExtractor {
    public String extract(File file, String fileType) throws IOException{
        return switch(fileType){
        case "PDF"->extractPDF(file);
        case "DOCX"->extractDOCX(file);
        default->throw new BusinessException(ResultCode.FILE_TYPE_NOT_SUPPORT);
        };
    }
    private String extractPDF(File file)throws IOException{
        try (PDDocument doc = PDDocument.load(file)) {      // PDFBox 2.x 的写法
            PDFTextStripper stripper = new PDFTextStripper();
            return stripper.getText(doc);
        }
    }
    private String extractDOCX(File file)throws IOException{
        try(FileInputStream fileInputStream=new FileInputStream(file);
            XWPFDocument xwpfDocument=new XWPFDocument(fileInputStream)){
            XWPFWordExtractor xwpfWordExtractor=new XWPFWordExtractor(xwpfDocument);
            return xwpfWordExtractor.getText();
        }
    }
}
