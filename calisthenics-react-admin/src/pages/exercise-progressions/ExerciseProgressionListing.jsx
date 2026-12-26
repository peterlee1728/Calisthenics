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

export default function ExerciseProgressionListing() {
  const { t } = useTranslation();
  const navigate = useNavigate();
  const [items, setItems] = useState([]);
  const [exercises, setExercises] = useState([]);
  const [progressions, setProgressions] = useState([]);
  const [search, setSearch] = useState("");
  const [target, setTarget] = useState(null);
  const [isLoading, setIsLoading] = useState(false);
  const [error, setError] = useState("");
  const [success, setSuccess] = useState("");

  const load = () => {
    api
      .get("/exercise-progressions")
      .then((res) => setItems(res.data))
      .catch(() => {});
  };

  useEffect(() => {
    load();
    api
      .get("/exercises")
      .then((res) => setExercises(res.data))
      .catch(() => {});
    api
      .get("/progressions")
      .then((res) => setProgressions(res.data))
      .catch(() => {});
  }, []);

  const rows = useMemo(() => {
    const exMap = Object.fromEntries(
      exercises.map((e) => [e.exerciseId, e.exerciseName])
    );
    const prMap = Object.fromEntries(
      progressions.map((p) => [p.progressionId, p.progressionName])
    );
    return items.map((i) => ({
      ...i,
      exerciseName: exMap[i.exerciseId] ?? i.exerciseId,
      progressionName: prMap[i.progressionId] ?? i.progressionId,
    }));
  }, [items, exercises, progressions]);

  const filtered = useMemo(() => {
    const q = search.toLowerCase();
    return rows.filter(
      (r) =>
        String(r.exerciseName).toLowerCase().includes(q) ||
        String(r.progressionName).toLowerCase().includes(q)
    );
  }, [rows, search]);

  const groups = useMemo(() => {
    const byExercise = new Map();
    for (const r of filtered) {
      if (!byExercise.has(r.exerciseId)) {
        byExercise.set(r.exerciseId, {
          exerciseId: r.exerciseId,
          exerciseName: r.exerciseName,
          steps: [],
        });
      }
      byExercise.get(r.exerciseId).steps.push(r);
    }
    const list = [...byExercise.values()];
    list.forEach((g) =>
      g.steps.sort((a, b) => a.sequenceOrder - b.sequenceOrder)
    );
    return list.sort((a, b) =>
      String(a.exerciseName).localeCompare(String(b.exerciseName))
    );
  }, [filtered]);

  const isActive = target?.status === "Active";
  const statusAction = isActive ? "deactivate" : "reactivate";

  const handleStatusChange = async () => {
    const item = target;
    setTarget(null);
    setError("");
    setSuccess("");
    setIsLoading(true);

    try {
      if (item.status === "Active") {
        await api.delete(`/exercise-progressions/${item.exerciseProgressionId}`);
      } else {
        await api.put(
          `/exercise-progressions/${item.exerciseProgressionId}/activate`
        );
      }
      setSuccess(t(`exerciseProgressions.${statusAction}Success`));
      load();
    } catch (err) {
      setError(getErrorMessage(err, t("exerciseProgressions.statusError")));
    } finally {
      setIsLoading(false);
    }
  };

  return (
    <div className="p-6">
      <Card>
        <CardHeader>
          <div className="flex items-center justify-between">
            <CardTitle>{t("exerciseProgressions.title")}</CardTitle>
            <Button onClick={() => navigate("/home/exercise-progressions/add")}>
              {t("exerciseProgressions.addExerciseProgression")}
            </Button>
          </div>
          <Input
            placeholder={t("exerciseProgressions.searchPlaceholder")}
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
                  <th className="pb-2 pr-4">{t("exerciseProgressions.progression")}</th>
                  <th className="pb-2 pr-4">{t("exerciseProgressions.sequenceOrder")}</th>
                  <th className="pb-2 pr-4">{t("exerciseProgressions.status")}</th>
                  <th className="pb-2">{t("exerciseProgressions.actions")}</th>
                </tr>
              </thead>
              {groups.length === 0 ? (
                <tbody>
                  <tr>
                    <td
                      colSpan={4}
                      className="py-4 text-center text-muted-foreground"
                    >
                      {t("exerciseProgressions.noResults")}
                    </td>
                  </tr>
                </tbody>
              ) : (
                groups.map((g) => (
                  <tbody key={g.exerciseId}>
                    <tr className="border-b bg-muted">
                      <th
                        colSpan={4}
                        scope="rowgroup"
                        className="px-2 py-2 text-left text-base font-semibold"
                      >
                        {g.exerciseName}
                      </th>
                    </tr>
                    {g.steps.map((r) => (
                    <tr key={r.exerciseProgressionId} className="border-b">
                      <td className="py-2 pr-4 pl-6">{r.progressionName}</td>
                      <td className="py-2 pr-4">{r.sequenceOrder}</td>
                      <td className="py-2 pr-4">
                        <span
                          className={
                            r.status === "Active"
                              ? "rounded-full bg-green-100 px-2 py-0.5 text-xs font-medium text-green-700"
                              : "rounded-full bg-muted px-2 py-0.5 text-xs font-medium text-muted-foreground"
                          }
                        >
                          {t(`exerciseProgressions.${(r.status || "").toLowerCase()}`)}
                        </span>
                      </td>
                      <td className="py-2">
                        <div className="flex gap-2">
                          <Button
                            variant="outline"
                            size="sm"
                            onClick={() =>
                              navigate(
                                `/home/exercise-progressions/${r.exerciseProgressionId}/edit`
                              )
                            }
                          >
                            {t("exerciseProgressions.edit")}
                          </Button>
                          <Button
                            variant={r.status === "Active" ? "destructive" : "default"}
                            size="sm"
                            className={
                              r.status === "Active"
                                ? ""
                                : "bg-green-600 text-white hover:bg-green-700"
                            }
                            disabled={isLoading}
                            onClick={() => setTarget(r)}
                          >
                            {r.status === "Active"
                              ? t("exerciseProgressions.deactivate")
                              : t("exerciseProgressions.reactivate")}
                          </Button>
                        </div>
                      </td>
                    </tr>
                    ))}
                  </tbody>
                ))
              )}
            </table>
          </div>
        </CardContent>
      </Card>

      <Dialog
        header={t(`exerciseProgressions.${statusAction}Title`)}
        visible={!!target}
        onHide={() => setTarget(null)}
        className="w-full max-w-md mx-4"
        draggable={false}
        headerClassName="px-6 pt-6 pb-4"
        contentClassName="px-6 pb-6"
        footer={
          <div className="flex justify-end gap-2 px-6 pb-6">
            <Button type="button" variant="outline" onClick={() => setTarget(null)}>
              {t("exerciseProgressions.cancel")}
            </Button>
            <Button
              type="button"
              variant={isActive ? "destructive" : "default"}
              className={isActive ? "" : "bg-green-600 text-white hover:bg-green-700"}
              onClick={handleStatusChange}
            >
              {t(`exerciseProgressions.${statusAction}`)}
            </Button>
          </div>
        }
      >
        <p className="m-0">
          {t(`exerciseProgressions.${statusAction}Message`, {
            name: target ? `${target.exerciseName} – ${target.progressionName}` : "",
          })}
        </p>
      </Dialog>
    </div>
  );
}
