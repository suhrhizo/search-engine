import com.sun.net.httpserver.HttpServer;

import org.apache.nutch.searcher.NutchBean;
import org.apache.nutch.searcher.Query;
import org.apache.nutch.searcher.Hits;
import org.apache.nutch.searcher.Hit;
import org.apache.nutch.searcher.HitDetails;
import org.apache.nutch.searcher.Summary;
import org.apache.nutch.util.NutchConfiguration;

import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;

public class SearchServer {

    public static void main(String[] args) throws Exception {

        HttpServer server = HttpServer.create(
            new InetSocketAddress(8081), 0
        );

        server.createContext("/", exchange -> {
            String query = "";
            String rawQuery = exchange.getRequestURI().getRawQuery();

            if (rawQuery != null && rawQuery.startsWith("q=")) {
                query = URLDecoder.decode(
                    rawQuery.substring(2), "UTF-8"
                );
            }

            StringBuilder html = new StringBuilder();

            html.append("<!DOCTYPE html><html lang='en'><head>");
            html.append("<meta charset='UTF-8'>");
            html.append("<meta name='viewport' content='width=device-width, initial-scale=1'>");
            html.append("<title>MySearch</title>");

            html.append("<style>");

            html.append("*{box-sizing:border-box}");
            html.append("body{margin:0;background:#fff;color:#202124;");
            html.append("font-family:Arial,Helvetica,sans-serif;font-size:16px}");

            html.append(".page{width:calc(100% - 64px);max-width:1200px;");
            html.append("margin:42px auto;padding-bottom:50px}");

            html.append(".brand{font-size:42px;font-weight:700;");
            html.append("letter-spacing:-1.5px;color:#4285f4;margin:0 0 8px}");

            html.append(".subtitle{color:#5f6368;margin:0 0 26px;font-size:15px}");

            html.append(".search-form{display:flex;gap:12px;width:100%;");
            html.append("max-width:1000px;margin-bottom:24px}");

            html.append(".search-input{flex:1;min-width:0;padding:15px 20px;");
            html.append("font-size:16px;border:1px solid #dadce0;");
            html.append("border-radius:30px;outline:none;transition:border .2s,box-shadow .2s}");

            html.append(".search-input:hover{box-shadow:0 1px 6px #00000018}");
            html.append(".search-input:focus{border-color:#4285f4;");
            html.append("box-shadow:0 1px 6px #4285f426}");

            html.append(".search-button{padding:0 28px;border:0;border-radius:30px;");
            html.append("background:#4285f4;color:white;font-size:15px;");
            html.append("font-weight:600;cursor:pointer;transition:background .2s}");

            html.append(".search-button:hover{background:#3367d6}");

            html.append(".meta{color:#70757a;font-size:14px;");
            html.append("margin:8px 0 26px}");

            html.append(".results{max-width:1000px}");

            html.append(".result{padding:0 0 23px;margin:0 0 23px;");
            html.append("border-bottom:1px solid #f0f0f0}");

            html.append(".url{font-size:13px;color:#188038;");
            html.append("margin-bottom:6px;overflow-wrap:anywhere}");

            html.append(".title{display:inline-block;font-size:20px;");
            html.append("line-height:1.4;color:#1a0dab;text-decoration:none;");
            html.append("margin-bottom:5px;overflow-wrap:anywhere}");

            html.append(".title:hover{text-decoration:underline}");

            html.append(".snippet{font-size:15px;line-height:1.65;");
            html.append("color:#4d5156;overflow-wrap:anywhere}");

            html.append(".empty{padding:20px 0;color:#5f6368;line-height:1.7}");

            html.append("@media(max-width:600px){");
            html.append(".page{width:calc(100% - 32px);margin:28px auto}");
            html.append(".brand{font-size:35px}");
            html.append(".subtitle{line-height:1.5;margin-bottom:20px}");
            html.append(".search-form{gap:8px}");
            html.append(".search-input{padding:13px 15px;font-size:15px}");
            html.append(".search-button{padding:0 17px}");
            html.append(".title{font-size:18px}");
            html.append(".snippet{font-size:14px}");
            html.append("}");

            html.append("</style></head><body>");

            html.append("<main class='page'>");
            html.append("<h1 class='brand'>MySearch</h1>");
            html.append("<p class='subtitle'>Search across five IITs and NIT Silchar</p>");

            html.append("<form class='search-form' method='GET' action='/'>");
            html.append("<input class='search-input' type='search' name='q' ");
            html.append("placeholder='Search institute websites...' value='");
            html.append(escapeHtml(query));
            html.append("' aria-label='Search institute websites'>");
            html.append("<button class='search-button' type='submit'>Search</button>");
            html.append("</form>");

            if (!query.trim().isEmpty()) {
                NutchBean bean = null;

                try {
                    bean = new NutchBean(NutchConfiguration.create());

                    Query parsedQuery = Query.parse(
                        query, NutchConfiguration.create()
                    );

                    Hits hits = bean.search(parsedQuery, 10);
                    long total = hits.getTotal();

                    html.append("<div class='meta'>Results found: ")
                        .append(total)
                        .append("</div>");

                    int count = (int) Math.min(total, 10);

                    if (count > 0) {
                        Hit[] found = hits.getHits(0, count);
                        HitDetails[] details = bean.getDetails(found);
                        Summary[] summaries = bean.getSummary(
                            details, parsedQuery
                        );

                        html.append("<section class='results'>");

                        for (int i = 0; i < count; i++) {
                            String url = details[i].getValue("url");
                            String title = details[i].getValue("title");

                            if (title == null || title.isEmpty()) {
                                title = url;
                            }

                            html.append("<article class='result'>");

                            html.append("<div class='url'>")
                                .append(escapeHtml(url))
                                .append("</div>");

                            html.append("<a class='title' href='")
                                .append(escapeHtml(url))
                                .append("'>")
                                .append(escapeHtml(title))
                                .append("</a>");

                            html.append("<div class='snippet'>")
                                .append(escapeHtml(
                                    summaries[i] == null
                                        ? ""
                                        : summaries[i].toString()
                                ))
                                .append("</div>");

                            html.append("</article>");
                        }

                        html.append("</section>");
                    } else {
                        html.append("<div class='empty'>");
                        html.append("<strong>No results found.</strong><br>");
                        html.append("Try different keywords or check your spelling.");
                        html.append("</div>");
                    }

                } catch (Exception e) {
                    html.append("<div class='empty'>");
                    html.append("Sorry, something went wrong while searching.");
                    html.append("</div>");
                    e.printStackTrace();
                } finally {
                    if (bean != null) {
                        try {
                            bean.close();
                        } catch (Exception ignored) {
                        }
                    }
                }
            }

            html.append("</main></body></html>");

            byte[] response = html.toString().getBytes(
                StandardCharsets.UTF_8
            );

            exchange.getResponseHeaders().set(
                "Content-Type", "text/html; charset=UTF-8"
            );

            exchange.sendResponseHeaders(200, response.length);

            try (OutputStream output = exchange.getResponseBody()) {
                output.write(response);
            }
        });

        server.start();

        System.out.println(
            "MySearch is running at http://localhost:8081"
        );
    }

    private static String escapeHtml(String text) {
        if (text == null) {
            return "";
        }

        return text.replace("&", "&amp;")
                   .replace("<", "&lt;")
                   .replace(">", "&gt;")
                   .replace("\"", "&quot;")
                   .replace("'", "&#39;");
    }
}
