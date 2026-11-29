package org.example.posinventorysystem.service.dto;

import org.example.posinventorysystem.model.Product;
import org.example.posinventorysystem.repo.ReportRepository.ProfitSummary;
import org.example.posinventorysystem.repo.ReportRepository.TopSellingProduct;

import java.math.BigDecimal;
import java.util.List;

/** Numbers for the admin dashboard cards. */
public record DashboardSummary(BigDecimal todaySales,
                               ProfitSummary todayProfit,
                               List<Product> lowStock,
                               List<TopSellingProduct> topProductsThisMonth) { }