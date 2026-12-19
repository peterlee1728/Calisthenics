import { useState } from "react";
import { Link, Navigate, useNavigate } from "react-router-dom";
import { useSelector } from "react-redux";
import { useTranslation } from "react-i18next";
import { api, getErrorMessage } from "@/api/client";
import { Button } from "@/components/ui/button";
import {
  Card,
  CardContent,
  CardFooter,
  CardHeader,
  CardDescription,
  CardTitle,
} from "@/components/ui/card";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { ShineBorder } from "@/components/ui/shine-border";
import "./LoginPage.scss";

const MIN_PASSWORD_LENGTH = 10;

// Steps: "email" -> "code" -> "password" -> "done"
export default function ForgotPasswordPage() {
  const { t } = useTranslation();
  const navigate = useNavigate();
  const isAuthenticated = useSelector(
    (state) => state.token.authState.loggedInAs
  );

  const [step, setStep] = useState("email");
  const [email, setEmail] = useState("");
  const [code, setCode] = useState("");
  const [newPassword, setNewPassword] = useState("");
  const [confirmPassword, setConfirmPassword] = useState("");
  const [error, setError] = useState("");
  const [info, setInfo] = useState("");
  const [isLoading, setIsLoading] = useState(false);

  if (isAuthenticated) {
    return <Navigate to="/home" replace />;
  }

  const sendCode = async () => {
    setError("");
    setInfo("");
    const trimmedEmail = email.trim();
    if (!trimmedEmail) {
      setError(t("forgotPassword.emailRequired"));
      return;
    }

    setIsLoading(true);
    try {
      await api.post("/auth/forgot-password", { email: trimmedEmail });
      setEmail(trimmedEmail);
      setInfo(t("forgotPassword.codeSent"));
      setStep("code");
    } catch (err) {
      setError(getErrorMessage(err, t("forgotPassword.genericError")));
    } finally {
      setIsLoading(false);
    }
  };

  const verifyCode = async () => {
    setError("");
    setInfo("");
    if (!/^\d{6}$/.test(code)) {
      setError(t("forgotPassword.codeInvalidFormat"));
      return;
    }

    setIsLoading(true);
    try {
      await api.post("/auth/verify-reset-code", { email, code });
      setStep("password");
    } catch (err) {
      setError(getErrorMessage(err, t("forgotPassword.genericError")));
    } finally {
      setIsLoading(false);
    }
  };

  const resetPassword = async () => {
    setError("");
    setInfo("");
    if (!newPassword || !confirmPassword) {
      setError(t("forgotPassword.passwordRequired"));
      return;
    }
    if (newPassword.length < MIN_PASSWORD_LENGTH) {
      setError(t("forgotPassword.passwordTooShort", { min: MIN_PASSWORD_LENGTH }));
      return;
    }
    if (newPassword !== confirmPassword) {
      setError(t("forgotPassword.passwordMismatch"));
      return;
    }

    setIsLoading(true);
    try {
      await api.post("/auth/reset-password", {
        email,
        code,
        newPassword,
        confirmPassword,
      });
      setStep("done");
    } catch (err) {
      setError(getErrorMessage(err, t("forgotPassword.genericError")));
    } finally {
      setIsLoading(false);
    }
  };

  const handleSubmit = (event) => {
    event.preventDefault();
    if (isLoading) return;
    if (step === "email") sendCode();
    else if (step === "code") verifyCode();
    else if (step === "password") resetPassword();
    else navigate("/login", { replace: true });
  };

  const descriptions = {
    email: t("forgotPassword.emailStepDescription"),
    code: t("forgotPassword.codeStepDescription", { email }),
    password: t("forgotPassword.passwordStepDescription"),
    done: t("forgotPassword.doneDescription"),
  };

  const buttonLabels = {
    email: t("forgotPassword.sendCode"),
    code: t("forgotPassword.verifyCode"),
    password: t("forgotPassword.resetPassword"),
    done: t("forgotPassword.backToLogin"),
  };

  return (
    <div className="login-page relative">
      <div className="login-container-left"></div>
      <div className="login-container-right">
        <Card className="relative w-full max-w-[350px] overflow-hidden">
          <ShineBorder shineColor={["#A07CFE", "#FE8FB5", "#FFBE7B"]} />
          <CardHeader>
            <CardTitle>
              {step === "done"
                ? t("forgotPassword.doneTitle")
                : t("forgotPassword.title")}
            </CardTitle>
            <CardDescription>{descriptions[step]}</CardDescription>
          </CardHeader>
          <CardContent>
            <form onSubmit={handleSubmit}>
              <div className="grid gap-4">
                {step === "email" && (
                  <div className="grid gap-2">
                    <Label htmlFor="email">{t("forgotPassword.email")}</Label>
                    <Input
                      id="email"
                      type="email"
                      placeholder="name@example.com"
                      value={email}
                      onChange={(event) => setEmail(event.target.value)}
                      autoComplete="email"
                      autoFocus
                    />
                  </div>
                )}

                {step === "code" && (
                  <div className="grid gap-2">
                    <Label htmlFor="code">{t("forgotPassword.code")}</Label>
                    <Input
                      id="code"
                      inputMode="numeric"
                      autoComplete="one-time-code"
                      maxLength={6}
                      placeholder="123456"
                      value={code}
                      onChange={(event) =>
                        setCode(event.target.value.replace(/\D/g, "").slice(0, 6))
                      }
                      className="tracking-[0.4em] text-center text-lg"
                      autoFocus
                    />
                    <button
                      type="button"
                      className="text-xs text-muted-foreground underline text-left"
                      onClick={sendCode}
                      disabled={isLoading}
                    >
                      {t("forgotPassword.resendCode")}
                    </button>
                  </div>
                )}

                {step === "password" && (
                  <>
                    <div className="grid gap-2">
                      <Label htmlFor="newPassword">
                        {t("forgotPassword.newPassword")}
                      </Label>
                      <Input
                        id="newPassword"
                        type="password"
                        value={newPassword}
                        onChange={(event) => setNewPassword(event.target.value)}
                        autoComplete="new-password"
                        autoFocus
                      />
                    </div>
                    <div className="grid gap-2">
                      <Label htmlFor="confirmPassword">
                        {t("forgotPassword.confirmPassword")}
                      </Label>
                      <Input
                        id="confirmPassword"
                        type="password"
                        value={confirmPassword}
                        onChange={(event) =>
                          setConfirmPassword(event.target.value)
                        }
                        autoComplete="new-password"
                      />
                    </div>
                  </>
                )}

                {info ? (
                  <p className="text-sm text-green-600 text-left">{info}</p>
                ) : null}
                {error ? (
                  <p className="text-sm text-red-600 text-left">{error}</p>
                ) : null}
              </div>
              {/* Lets Enter submit the form */}
              <button type="submit" className="hidden" aria-hidden="true" />
            </form>
          </CardContent>
          <CardFooter className="flex flex-col gap-3">
            <Button
              type="button"
              className="w-full"
              onClick={handleSubmit}
              disabled={isLoading}
            >
              {buttonLabels[step]}
            </Button>
            {step !== "done" && (
              <Link
                to="/login"
                className="text-sm text-muted-foreground underline"
              >
                {t("forgotPassword.backToLogin")}
              </Link>
            )}
          </CardFooter>
        </Card>
      </div>
    </div>
  );
}
