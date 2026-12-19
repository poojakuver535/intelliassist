package com.intelliassist.ai;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.encryption.InvalidPasswordException;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Component;

import com.intelliassist.exception.BadRequestException;

/** Uses Apache PDFBox to read the text of each page of a PDF. */
@Component
public class PdfTextExtractor {

    /** @return one String per page (page 1 at index 0) */
    public List<String> extractPages(byte[] pdfBytes) {
        try (PDDocument document = Loader.loadPDF(pdfBytes)) {
            PDFTextStripper stripper = new PDFTextStripper();
            stripper.setSortByPosition(true);
            int pageCount = document.getNumberOfPages();
            List<String> pages = new ArrayList<>(pageCount);
            for (int page = 1; page <= pageCount; page++) {
                stripper.setStartPage(page);
                stripper.setEndPage(page);
                pages.add(stripper.getText(document));
            }
            boolean hasText = pages.stream().anyMatch(p -> p != null && !p.isBlank());
            if (!hasText) {
                throw new BadRequestException(
                        "No readable text found in this PDF. Scanned/image-only PDFs are not supported.");
            }
            return pages;
        } catch (InvalidPasswordException e) {
            throw new BadRequestException("This PDF is password-protected. Please upload an unprotected file.");
        } catch (IOException e) {
            throw new BadRequestException("Could not read the PDF file: " + e.getMessage());
        }
    }
}
