package com.colegio.service;

import com.colegio.util.Config;

import javax.mail.Authenticator;
import javax.mail.Message;
import javax.mail.PasswordAuthentication;
import javax.mail.Session;
import javax.mail.Transport;
import javax.mail.internet.InternetAddress;
import javax.mail.internet.MimeMessage;
import java.util.Properties;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Envío de correos. Si mail.host está vacío no se envía nada: el mensaje se imprime en la
 * consola de Tomcat (modo demostración).
 */
public class MailService {

    private static final Logger LOG = Logger.getLogger(MailService.class.getName());

    public boolean enviar(String destino, String asunto, String texto) {
        String host = Config.get("mail.host");
        if (host.isEmpty()) {
            LOG.info("[MAIL no configurado] Para: " + destino + " | " + asunto + "\n" + texto);
            return false;
        }
        try {
            Properties props = new Properties();
            props.put("mail.smtp.auth", "true");
            props.put("mail.smtp.starttls.enable", "true");
            props.put("mail.smtp.host", host);
            props.put("mail.smtp.port", Config.get("mail.port", "587"));

            final String user = Config.get("mail.user");
            final String pass = Config.get("mail.password");
            Session session = Session.getInstance(props, new Authenticator() {
                @Override
                protected PasswordAuthentication getPasswordAuthentication() {
                    return new PasswordAuthentication(user, pass);
                }
            });

            MimeMessage msg = new MimeMessage(session);
            msg.setFrom(new InternetAddress(Config.get("mail.from", user)));
            msg.setRecipients(Message.RecipientType.TO, InternetAddress.parse(destino));
            msg.setSubject(asunto, "UTF-8");
            msg.setText(texto, "UTF-8");
            Transport.send(msg);
            return true;
        } catch (Exception e) {
            LOG.log(Level.WARNING, "No se pudo enviar el correo a " + destino, e);
            return false;
        }
    }
}
