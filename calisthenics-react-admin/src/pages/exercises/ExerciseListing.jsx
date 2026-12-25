import { useState, useEffect, useMemo } from "react";
import { useNavigate } from "react-router-dom";
import { useTranslation } from "react-i18next";
import { Dialog } from "primereact/dialog";
import { api, getErrorMessage } from "@/api/client";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import {
  Card,
  CardContent,
  CardHeader,
  CardTitle,
} from "@/components/ui/card";

export default function ExerciseListing() {
  const { t } = useTranslation();
  const navigate = useNavigate();
  const [exercises, setExercises] = useState([]);
  const [search, setSearch] = useState("");
  const [target, setTarget] = useState(null);
  const [isLoading, setIsLoading] = useState(false);
  const [error, setError] = useState("");
  const [success, setSuccess] = useState("");

  const load = () => {
    api
      .get("/exercises")
      .then((res) => setExercises(res.data))
      .catch(() => {});
  };

  useEffect(load, []);

  const isActive = target?.status === "Active";
  const statusAction = isActive ? "deactivate" : "reactivate";

  const handleStatusChange = async () => {
    const exercise = target;
    setTarget(null);
    setError("");
    setSuccess("");
    setIsLoading(true);

    try {
      if (exercise.status === "Active") {
        await api.delete(`/exercises/${exercise.exerciseId}`);
      } else {
        await api.put(`/exercises/${exercise.exerciseId}/activate`);
      }
      setSuccess(t(`exercises.${statusAction}Success`));
      load();
    } catch (err) {
      setError(getErrorMessage(err, t("exercises.statusError")));
    } finally {
      setIsLoading(false);
    }
  };

  const filtered = useMemo(() => {
    const q = search.toLowerCase();
    return exercises.filter(
      (e) =>
        e.exerciseName?.toLowerCase().includes(q) ||
        e.exerciseDifficulty?.toLowerCase().includes(q)
    );
  }, [exercises, search]);

  return (
    <div className="p-6">
      <Card>
        <CardHeader>
          <div className="flex items-center justify-between">
            <CardTitle>{t("exercises.title")}</CardTitle>
            <Button onClick={() => navigate("/home/exercises/add")}>
              {t("exercises.addExercise")}
            </Button>
          </div>
          <Input
            placeholder={t("exercises.searchPlaceholder")}
            value={search}
            onChange={(e) => setSearch(e.target.value)}
            className="mt-2 max-w-sm"
          />
          {error && <p className="text-sm text-destructive mt-2">{error}</p>}
          {success && <p className="text-sm text-green-600 mt-2">{success}</p>}
        </CardHeader>
        <CardContent>
          <div className="overflow-x-auto">
            <table className="w-full text-sm">
              <thead>
                <tr className="border-b text-left">
                  <th className="pb-2 pr-4">{t("exercises.name")}</th>
                  <th className="pb-2 pr-4">{t("exercises.description")}</th>
                  <th className="pb-2 pr-4">{t("exercises.difficulty")}</th>
                  <th className="pb-2 pr-4">{t("exercises.status")}</th>
                  <th className="pb-2">{t("exercises.actions")}</th>
                </tr>
              </thead>
              <tbody>
                {filtered.length === 0 ? (
                  <tr>
                    <td
                      colSpan={5}
                      className="py-4 text-center text-muted-foreground"
                    >
                      {t("exercises.noResults")}
                    </td>
                  </tr>
                ) : (
                  filtered.map((e) => (
                    <tr key={e.exerciseId} className="border-b">
                      <td className="py-2 pr-4">{e.exerciseName}</td>
                      <td className="py-2 pr-4 max-w-xs truncate">
                        {e.exerciseDescription}
                      </td>
                      <td className="py-2 pr-4">{e.exerciseDifficulty}</td>
                      <td className="py-2 pr-4">
                        <span
                          className={
                            e.status === "Active"
                              ? "rounded-full bg-green-100 px-2 py-0.5 text-xs font-medium text-green-700"
                              : "rounded-full bg-muted px-2 py-0.5 text-xs font-medium text-muted-foreground"
                          }
                        >
                          {t(`exercises.${(e.status || "").toLowerCase()}`)}
                        </span>
                      </td>
                      <td className="py-2">
                        <div className="flex gap-2">
                          <Button
                            variant="outline"
                            size="sm"
                            onClick={() =>
                              navigate(`/home/exercises/${e.exerciseId}/edit`)
                            }
                          >
                            {t("exercises.edit")}
                          </Button>
                          <Button
                            variant={e.status === "Active" ? "destructive" : "outline"}
                            size="sm"
                            disabled={isLoading}
                            onClick={() => setTarget(e)}
                          >
                            {e.status === "Active"
                              ? t("exercises.deactivate")
                              : t("exercises.reactivate")}
                          </Button>
                        </div>
                      </td>
                    </tr>
                  ))
                )}
              </tbody>
            </table>
          </div>
        </CardContent>
      </Card>

      <Dialog
        header={t(`exercises.${statusAction}Title`)}
        visible={!!target}
        onHide={() => setTarget(null)}
        className="w-full max-w-md mx-4"
        draggable={false}
        headerClassName="px-6 pt-6 pb-4"
        contentClassName="px-6 pb-6"
        footer={
          <div className="flex justify-end gap-2 px-6 pb-6">
            <Button type="button" variant="outline" onClick={() => setTarget(null)}>
              {t("exercises.cancel")}
            </Button>
            <Button
              type="button"
              variant={isActive ? "destructive" : "default"}
              onClick={handleStatusChange}
            >
              {t(`exercises.${statusAction}`)}
            </Button>
          </div>
        }
      >
        <p className="m-0">
          {t(`exercises.${statusAction}Message`, { name: target?.exerciseName })}
        </p>
      </Dialog>
    </div>
  );
}
