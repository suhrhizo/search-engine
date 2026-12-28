import com.sun.net.httpserver.HttpServer;
import org.apache.nutch.searcher.*;
import org.apache.nutch.util.NutchConfiguration;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;

public class SearchServer {
    public static void main(String[] args) throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress(8081), 0);

        server.createContext("/", exchange -> {
            String query = "";
            String raw = exchange.getRequestURI().getRawQuery();

            if (raw != null && raw.startsWith("q=")) {
                query = URLDecoder.decode(raw.substring(2), "UTF-8");
            }

            StringBuilder html = new StringBuilder();
            html.append("<!DOCTYPE html><html lang='en'><head>");
            html.append("<meta charset='UTF-8'>");
            html.append("<meta name='viewport' content='width=device-width,initial-scale=1'>");
            html.append("<title>MySearch</title><style>");

            html.append("*{box-sizing:border-box}");
            html.append("body{margin:0;background:#fff;color:#202124;");
            html.append("font-family:Arial,Helvetica,sans-serif;font-size:15px}");
            html.append(".page{max-width:1350px;width:calc(100% - 64px);");
            html.append("margin:30px auto 50px}");
            html.append(".header{display:flex;justify-content:space-between;");
            html.append("align-items:center;gap:20px;margin-bottom:26px}");
            html.append(".logo{font-size:42px;letter-spacing:-1.5px;");
            html.append("font-weight:500;color:#294568;margin:0}");
            html.append(".logo span{color:#2167ed;font-weight:700}");
            html.append(".subtitle{margin:8px 0 0;color:#7185a5;font-size:15px}");
            html.append(".badge{background:#eef4ff;color:#2862c8;");
            html.append("border-radius:22px;padding:10px 16px;font-size:13px;");
            html.append("white-space:nowrap}");
            html.append(".search-wrap{max-width:780px;margin:0 auto 28px}");
            html.append(".search-form{display:flex;align-items:center;gap:10px;");
            html.append("border:1px solid #d6deeb;border-radius:40px;padding:7px 9px 7px 18px;");
            html.append("box-shadow:0 2px 6px #1c3d6610;transition:box-shadow .2s}");
            html.append(".search-form:focus-within{box-shadow:0 2px 10px #2563eb20;");
            html.append("border-color:#b5c9ef}");
            html.append(".search-icon{font-size:21px;color:#607796}");
            html.append(".search-input{flex:1;min-width:0;border:0;outline:0;");
            html.append("font-size:16px;padding:10px 5px;background:transparent;color:#202124}");
            html.append(".search-button{height:44px;width:52px;border:0;border-radius:30px;");
            html.append("background:#2875f5;color:white;font-size:20px;cursor:pointer}");
            html.append(".search-button:hover{background:#155bd1}");
            html.append(".meta{color:#7185a5;margin:0 0 18px;font-size:14px}");
            html.append(".results{border-top:1px solid #e4eaf2}");
            html.append(".result{padding:25px 0 21px;border-bottom:1px solid #e4eaf2;");
            html.append("max-width:1100px}");
            html.append(".url{font-size:14px;color:#159b87;margin-bottom:6px;");
            html.append("overflow-wrap:anywhere}");
            html.append(".title{display:inline-block;color:#155eef;text-decoration:none;");
            html.append("font-size:20px;line-height:1.4;margin-bottom:5px;");
            html.append("overflow-wrap:anywhere}");
            html.append(".title:hover{text-decoration:underline}");
            html.append(".snippet{font-size:15px;line-height:1.6;color:#667e9f;");
            html.append("overflow-wrap:anywhere}");
            html.append(".message{padding:25px 0;color:#667e9f;line-height:1.7}");
            html.append("@media(max-width:600px){");
            html.append(".page{width:calc(100% - 32px);margin-top:22px}");
            html.append(".header{align-items:flex-start;margin-bottom:22px}");
            html.append(".logo{font-size:34px}.subtitle{font-size:13px;line-height:1.5}");
            html.append(".badge{font-size:11px;padding:8px 10px}");
            html.append(".search-wrap{margin-bottom:24px}");
            html.append(".search-input{font-size:15px}.result{padding:20px 0}");
            html.append(".title{font-size:18px}.snippet{font-size:14px}");
            html.append("}");
            html.append("</style></head><body><main class='page'>");

            html.append("<header class='header'><div>");
            html.append("<h1 class='logo'>My<span>Search</span></h1>");
            html.append("<p class='subtitle'>Search across five IITs and NIT Silchar</p>");
            html.append("</div><div class='badge'>IITs + NIT Silchar</div></header>");

            html.append("<div class='search-wrap'><form class='search-form' method='GET' action='/'>");
            html.append("<span class='search-icon' aria-hidden='true'>&#9906;</span>");
            html.append("<input class='search-input' type='search' name='q' ");
            html.append("placeholder='Search institute websites...' aria-label='Search' value='");
            html.append(escapeHtml(query)).append("'>");
            html.append("<button class='search-button' type='submit' aria-label='Search'>&#8981;</button>");
            html.append("</form></div>");

            if (!query.trim().isEmpty()) {
                NutchBean bean = null;
                try {
                    bean = new NutchBean(NutchConfiguration.create());
                    Query parsed = Query.parse(query, NutchConfiguration.create());
                    Hits hits = bean.search(parsed, 10);
                    long total = hits.getTotal();

                    html.append("<p class='meta'>").append(total);
                    html.append(total == 1 ? " result found" : " results found");
                    html.append("</p>");

                    int count = (int)Math.min(total, 10);
                    if (count > 0) {
                        Hit[] found = hits.getHits(0, count);
                        HitDetails[] details = bean.getDetails(found);
                        Summary[] summaries = bean.getSummary(details, parsed);

                        html.append("<section class='results'>");
                        for (int i = 0; i < count; i++) {
                            String url = details[i].getValue("url");
                            String title = details[i].getValue("title");
                            if (title == null || title.isEmpty()) title = url;

                            html.append("<article class='result'>");
                            html.append("<div class='url'>").append(escapeHtml(url)).append("</div>");
                            html.append("<a class='title' href='")
                                .append(escapeHtml(url)).append("'>")
                                .append(escapeHtml(title)).append("</a>");
                            html.append("<div class='snippet'>")
                                .append(escapeHtml(summaries[i] == null ? "" : summaries[i].toString()))
                                .append("</div></article>");
                        }
                        html.append("</section>");
                    } else {
                        html.append("<div class='message'><strong>No results found.</strong><br>");
                        html.append("Try different keywords or check your spelling.</div>");
                    }
                } catch (Exception e) {
                    html.append("<p class='message'>Something went wrong while searching. Please try again.</p>");
                    e.printStackTrace();
                } finally {
                    if (bean != null) {
                        try { bean.close(); } catch (Exception ignored) {}
                    }
                }
            }

            html.append("</main></body></html>");
            byte[] response = html.toString().getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "text/html; charset=UTF-8");
            exchange.sendResponseHeaders(200, response.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(response);
            }
        });

        server.start();
        System.out.println("MySearch is running at http://localhost:8081");
    }

    private static String escapeHtml(String text) {
        if (text == null) return "";
        return text.replace("&", "&amp;")
                   .replace("<", "&lt;")
                   .replace(">", "&gt;")
                   .replace("\"", "&quot;")
                   .replace("'", "&#39;");
    }
}
