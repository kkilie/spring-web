package com.example.web.market;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.example.web.market.dto.ChartSeries;
import com.example.web.market.dto.DailyBar;
import com.example.web.market.dto.StockInfo;
import com.example.web.market.dto.StockQuote;

/**
 * 증권 API
 *
 * GET /api/market/stocks/search?q=삼성      종목 검색 (종목명 또는 코드)
 * GET /api/market/stocks/{code}/quote      현재가  ← 화면이 10초마다 호출
 * GET /api/market/stocks/{code}/daily      종목 일봉
 * GET /api/market/overview                 시장 동향 (코스피, 코스닥, 환율, HLB 일봉)
 */
@RestController
@RequestMapping("/api/market")
public class MarketController {

    private final MarketService marketService;

    public MarketController(MarketService marketService) {
        this.marketService = marketService;
    }

    @GetMapping("/stocks/search")
    public List<StockInfo> search(@RequestParam("q") String query) {
        return marketService.search(query);
    }

    @GetMapping("/stocks/{code}/quote")
    public StockQuote quote(@PathVariable String code) {
        return marketService.quote(code);
    }

    @GetMapping("/stocks/{code}/daily")
    public List<DailyBar> daily(@PathVariable String code, @RequestParam(defaultValue = "90") int days) {
        return marketService.daily(code, Math.clamp(days, 20, 250));
    }

    @GetMapping("/overview")
    public List<ChartSeries> overview(@RequestParam(defaultValue = "90") int days) {
        return marketService.overview(Math.clamp(days, 20, 250));
    }
}
