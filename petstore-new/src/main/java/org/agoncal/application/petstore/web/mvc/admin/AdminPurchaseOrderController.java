package org.agoncal.application.petstore.web.mvc.admin;

import org.agoncal.application.petstore.aop.Loggable;
import org.agoncal.application.petstore.model.PurchaseOrder;
import org.agoncal.application.petstore.service.PurchaseOrderService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;

/**
 * Admin search + view for {@link PurchaseOrder}. The legacy app exposes <em>no</em> create
 * page for purchase orders (orders are placed via the shopping checkout flow); this controller
 * mirrors that surface (search + view + delete).
 */
@Controller
@RequestMapping("/admin/purchaseOrder")
@Loggable
public class AdminPurchaseOrderController {

    private final PurchaseOrderService purchaseOrderService;

    public AdminPurchaseOrderController(PurchaseOrderService purchaseOrderService) {
        this.purchaseOrderService = purchaseOrderService;
    }

    @GetMapping("/search")
    public String search(@ModelAttribute("example") PurchaseOrder example, Model model) {
        model.addAttribute("items", purchaseOrderService.page(example, 0, 100));
        return "admin/purchaseOrder/search";
    }

    @GetMapping("/view/{id}")
    public String view(@PathVariable("id") Long id, Model model) {
        model.addAttribute("entity", purchaseOrderService.findById(id));
        return "admin/purchaseOrder/view";
    }

    @PostMapping("/delete/{id}")
    public String delete(@PathVariable("id") Long id) {
        PurchaseOrder attached = purchaseOrderService.findById(id);
        if (attached != null) {
            purchaseOrderService.removeOrder(attached);
        }
        return "redirect:/admin/purchaseOrder/search";
    }
}
