package com.ai.interview.service;

import com.ai.interview.model.InterviewResult;
import com.itextpdf.kernel.pdf.*;
import com.itextpdf.layout.*;
import com.itextpdf.layout.element.Paragraph;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;

@Service
public class PdfService {

    public byte[] generatePdf(InterviewResult result) {

        try {
            ByteArrayOutputStream out = new ByteArrayOutputStream();

            PdfWriter writer = new PdfWriter(out);
            PdfDocument pdf = new PdfDocument(writer);
            Document document = new Document(pdf);

            document.add(new Paragraph("📄 Interview Evaluation Report"));
            document.add(new Paragraph("================================="));

            document.add(new Paragraph(" "));
            document.add(new Paragraph("Question: " + result.getQuestion()));

            document.add(new Paragraph(" "));
            document.add(new Paragraph("Answer: " + result.getAnswer()));

            document.add(new Paragraph(" "));
            document.add(new Paragraph("Score: " + result.getScore() + "/10"));

            document.add(new Paragraph(" "));
            document.add(new Paragraph("Feedback: " + result.getFeedback()));

            document.close();

            return out.toByteArray();

        } catch (Exception e) {
            throw new RuntimeException("PDF generation failed");
        }
    }
}