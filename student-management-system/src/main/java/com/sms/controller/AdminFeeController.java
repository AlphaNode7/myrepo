package com.sms.controller;

import com.sms.model.FeePayment;
import com.sms.model.Student;
import com.sms.repository.BatchRepository;
import com.sms.repository.FeePaymentRepository;
import com.sms.repository.StudentRepository;
import com.sms.service.FeeStatus;
import com.sms.service.StudentService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.util.List;

/** Admin: fee status and payments. */
@Controller
@RequestMapping("/admin/fees")
public class AdminFeeController {

    private final StudentRepository students;
    private final BatchRepository batches;
    private final FeePaymentRepository payments;
    private final StudentService studentService;

    public AdminFeeController(StudentRepository students, BatchRepository batches,
                              FeePaymentRepository payments, StudentService studentService) {
        this.students = students;
        this.batches = batches;
        this.payments = payments;
        this.studentService = studentService;
    }

    @GetMapping
    public String fees(@RequestParam(required = false) Long batchId,
                       @RequestParam(required = false) String status, Model model) {
        List<Student> list = batchId == null ? students.findAll()
                : students.findByBatchOrderByRollNoAsc(batches.findById(batchId).orElseThrow());
        List<FeeStatus> fees = list.stream().map(studentService::feeStatus)
                .filter(f -> status == null || status.isBlank() || f.status().equals(status))
                .toList();
        model.addAttribute("fees", fees);
        model.addAttribute("batches", batches.findAll());
        model.addAttribute("batchId", batchId);
        model.addAttribute("status", status);
        return "admin/fees";
    }

    @GetMapping("/{studentId}")
    public String studentFees(@PathVariable Long studentId, Model model) {
        Student s = students.findById(studentId).orElseThrow();
        model.addAttribute("fee", studentService.feeStatus(s));
        model.addAttribute("payments", payments.findByStudentOrderByPaymentDateDesc(s));
        model.addAttribute("today", LocalDate.now());
        return "admin/fee-student";
    }

    @PostMapping("/{studentId}/pay")
    public String addPayment(@PathVariable Long studentId, @RequestParam double amount,
                             @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate paymentDate,
                             @RequestParam String paymentMode,
                             @RequestParam(required = false) String receiptNo,
                             @RequestParam(required = false) String remarks,
                             RedirectAttributes ra) {
        if (amount <= 0) {
            ra.addFlashAttribute("error", "Amount must be greater than zero");
        } else {
            FeePayment p = new FeePayment();
            p.setStudent(students.findById(studentId).orElseThrow());
            p.setAmount(amount);
            p.setPaymentDate(paymentDate);
            p.setPaymentMode(paymentMode);
            p.setReceiptNo(receiptNo);
            p.setRemarks(remarks);
            payments.save(p);
            ra.addFlashAttribute("success", "Payment of Rs. " + amount + " recorded");
        }
        return "redirect:/admin/fees/" + studentId;
    }

    @PostMapping("/payments/{id}/delete")
    public String deletePayment(@PathVariable Long id, RedirectAttributes ra) {
        FeePayment p = payments.findById(id).orElseThrow();
        Long sid = p.getStudent().getId();
        payments.delete(p);
        ra.addFlashAttribute("success", "Payment removed");
        return "redirect:/admin/fees/" + sid;
    }
}
