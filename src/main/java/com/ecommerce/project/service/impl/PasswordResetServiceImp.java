package com.ecommerce.project.service.impl;

import com.ecommerce.project.repository.ResetTokenRepository;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.Optional;

import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import com.ecommerce.project.entity.ResetToken;
import com.ecommerce.project.entity.User;
import com.ecommerce.project.repository.UserRepository;
import com.ecommerce.project.service.PasswordResetService;
import com.fasterxml.jackson.databind.JsonSerializable.Base;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class PasswordResetServiceImp implements PasswordResetService {

    private final ResetTokenRepository resetTokenRepository;

    private final UserRepository userRepository;

    private final SecureRandom secureRandom;

    private final Base64.Encoder base64Encoder;

    private final JavaMailSender mailSender;

    @Override
    public void processRequest(String email) {
        Optional<User> userOpt = userRepository.findByEmail(email);
        if (userOpt.isEmpty())
            return;
        User user = userOpt.get();
        String token = this.makeResetToken();
        ResetToken record = new ResetToken();
        record.setToken(token);
        record.setUser(user);
        record.setExpiresAt(LocalDateTime.now().plusMinutes(10));

        resetTokenRepository.save(record);
        sendEmail(user.getEmail(), token);

    }

    @Override
    public String makeResetToken() {
        byte[] randomBytes = new byte[32];
        secureRandom.nextBytes(randomBytes);
        return base64Encoder.encodeToString(randomBytes);
    }

    @Override
    public void sendEmail(String email, String token) {
        String resetUrl = "http://localhost:5173/reset-password?token=" + token;

        String htmlContent = """
                <!DOCTYPE html>
                <html lang="en">
                <head>
                    <meta charset="UTF-8" />
                    <meta name="viewport" content="width=device-width, initial-scale=1.0" />
                    <title>Reset Your Password – Shofipy</title>
                </head>

                <body style="margin:0;padding:0;background-color:#eef2ff;font-family:'Segoe UI',Arial,sans-serif;">

                  <table width="100%%" cellpadding="0" cellspacing="0" style="background-color:#eef2ff;padding:40px 16px;">
                    <tr>
                      <td align="center">
                        <table width="600" cellpadding="0" cellspacing="0" style="max-width:600px;width:100%%;">

                          <!-- ═══ HEADER ═══ -->
                          <tr>
                            <td style="background:linear-gradient(135deg,#1d4ed8 0%%,#2563eb 60%%,#3b82f6 100%%);border-radius:20px 20px 0 0;padding:36px 40px 28px;text-align:center;">
                              <!-- Logo row -->
                              <table cellpadding="0" cellspacing="0" style="margin:0 auto 16px;">
                                <tr>
                                  <td style="background:rgba(255,255,255,0.18);border-radius:14px;padding:10px 16px;vertical-align:middle;">
                                    <!-- Cart icon (SVG) -->
                                    <svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="white" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" style="display:block;">
                                      <path d="M6 2 3 6v14a2 2 0 0 0 2 2h14a2 2 0 0 0 2-2V6l-3-4z"/>
                                      <line x1="3" y1="6" x2="21" y2="6"/>
                                      <path d="M16 10a4 4 0 0 1-8 0"/>
                                    </svg>
                                  </td>
                                  <td style="padding-left:10px;vertical-align:middle;">
                                    <span style="font-size:22px;font-weight:800;color:#ffffff;letter-spacing:-0.5px;">Shofipy</span>
                                  </td>
                                </tr>
                              </table>
                              <p style="margin:0;color:#bfdbfe;font-size:13px;letter-spacing:0.5px;">YOUR GAME STORE</p>
                            </td>
                          </tr>

                          <!-- ═══ HERO BANNER ═══ -->
                          <tr>
                            <td style="background:#1e3a8a;padding:28px 40px 24px;text-align:center;">
                              <!-- Shield icon -->
                              <div style="display:inline-block;background:rgba(255,255,255,0.1);border-radius:50%%;padding:18px;margin-bottom:14px;">
                                <svg width="38" height="38" viewBox="0 0 24 24" fill="none" stroke="#93c5fd" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round">
                                  <path d="M12 22s8-4 8-10V5l-8-3-8 3v7c0 6 8 10 8 10z"/>
                                  <polyline points="9 12 11 14 15 10"/>
                                </svg>
                              </div>
                              <h1 style="margin:0 0 8px;color:#ffffff;font-size:26px;font-weight:800;letter-spacing:-0.5px;">Reset Your Password</h1>
                              <p style="margin:0;color:#93c5fd;font-size:14px;line-height:1.5;">We got a request to reset your Shofipy account password.</p>
                            </td>
                          </tr>

                          <!-- ═══ BODY ═══ -->
                          <tr>
                            <td style="background:#ffffff;padding:40px 40px 32px;">

                              <p style="margin:0 0 16px;font-size:15px;color:#374151;line-height:1.7;">
                                Hi there,
                              </p>
                              <p style="margin:0 0 24px;font-size:15px;color:#374151;line-height:1.7;">
                                Someone requested a password reset for the Shofipy account associated with this email address.
                                If this was you, click the button below to choose a new password.
                              </p>

                              <!-- CTA Button -->
                              <table cellpadding="0" cellspacing="0" style="margin:0 auto 28px;">
                                <tr>
                                  <td style="border-radius:14px;background:linear-gradient(135deg,#2563eb,#3b82f6);box-shadow:0 6px 20px rgba(37,99,235,0.40);">
                                    <a href="%s"
                                       style="display:inline-block;padding:16px 44px;color:#ffffff;font-size:16px;font-weight:700;text-decoration:none;letter-spacing:0.2px;border-radius:14px;">
                                      Reset Password →
                                    </a>
                                  </td>
                                </tr>
                              </table>

                              <!-- Expiry notice -->
                              <table cellpadding="0" cellspacing="0" width="100%%" style="background:#fff7ed;border:1px solid #fed7aa;border-radius:12px;margin-bottom:24px;">
                                <tr>
                                  <td style="padding:14px 18px;vertical-align:top;width:28px;">
                                    <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="#ea580c" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
                                      <circle cx="12" cy="12" r="10"/><polyline points="12 6 12 12 16 14"/>
                                    </svg>
                                  </td>
                                  <td style="padding:14px 18px 14px 0;font-size:13px;color:#9a3412;line-height:1.6;">
                                    <strong>This link expires in 10 minutes.</strong><br/>
                                    After that, you'll need to request a new one.
                                  </td>
                                </tr>
                              </table>

                              <!-- Fallback URL -->
                              <p style="margin:0 0 8px;font-size:13px;color:#6b7280;line-height:1.6;">
                                If the button above doesn't work, copy and paste this link into your browser:
                              </p>
                              <p style="margin:0 0 28px;font-size:12px;word-break:break-all;color:#2563eb;">%s</p>

                              <!-- Separator -->
                              <hr style="border:none;border-top:1px solid #f1f5f9;margin:0 0 24px;" />

                              <!-- Ignore notice -->
                              <table cellpadding="0" cellspacing="0" width="100%%" style="background:#f8fafc;border:1px solid #e2e8f0;border-radius:12px;">
                                <tr>
                                  <td style="padding:14px 18px;vertical-align:top;width:28px;">
                                    <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="#64748b" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
                                      <circle cx="12" cy="12" r="10"/><line x1="12" y1="8" x2="12" y2="12"/><line x1="12" y1="16" x2="12.01" y2="16"/>
                                    </svg>
                                  </td>
                                  <td style="padding:14px 18px 14px 0;font-size:13px;color:#475569;line-height:1.6;">
                                    If you didn't request a password reset, you can safely ignore this email.
                                    Your password will remain unchanged.
                                  </td>
                                </tr>
                              </table>

                            </td>
                          </tr>

                          <!-- ═══ FOOTER ═══ -->
                          <tr>
                            <td style="background:#f1f5f9;border-radius:0 0 20px 20px;padding:24px 40px;text-align:center;">
                              <p style="margin:0 0 8px;font-size:12px;color:#94a3b8;">
                                © 2026 Shofipy. All rights reserved.
                              </p>
                              <p style="margin:0;font-size:12px;color:#cbd5e1;">
                                This is an automated message — please do not reply to this email.
                              </p>
                            </td>
                          </tr>

                        </table>
                      </td>
                    </tr>
                  </table>

                </body>
                </html>
                """.formatted(resetUrl, resetUrl);

        try {
            MimeMessage message = mailSender.createMimeMessage();

            MimeMessageHelper helper = new MimeMessageHelper(
                    message,
                    true,
                    "UTF-8");

            helper.setTo(email);
            helper.setSubject("Reset Your Shofipy Password");

            helper.setText(htmlContent, true);

            mailSender.send(message);

        } catch (MessagingException e) {
            throw new RuntimeException(
                    "Failed to send reset password email",
                    e);
        }
    }

}
