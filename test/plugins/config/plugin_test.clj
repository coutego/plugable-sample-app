(ns plugins.config-test
  (:require [clojure.test :refer :all]
            [plugins.config :as config]))

(deftest setting-validation-tests
  (testing "Basic setting validation"
    (let [setting {:name :test-setting
                  :type :text}]
      (#'config/validate-setting-value setting "valid text")
      (is (thrown? clojure.lang.ExceptionInfo
                   (#'config/validate-setting-value setting 123)))))

  (testing "Choice validation"
    (let [setting {:name :test-choice
                  :type :choice
                  :choices ["a" "b" "c"]}]
      (#'config/validate-setting-value setting "a")
      (is (thrown? clojure.lang.ExceptionInfo
                   (#'config/validate-setting-value setting "d")))))

  (testing "Custom validator"
    (let [setting {:name :test-custom
                  :type :text
                  :validator #(when-not (re-matches #"[A-Z]+" %)
                              "Must be uppercase letters only")}]
      (#'config/validate-setting-value setting "ABC")
      (is (thrown? clojure.lang.ExceptionInfo
                   (#'config/validate-setting-value setting "abc"))))))

(deftest settings-processing-test
  (testing "Process settings extension point"
    (let [settings [{:name :setting1 :type :text}
                   {:name :setting2 :type :integer}]
          db {}
          result (#'config/process-settings db [settings])]
      (is (= settings (vals (:config/settings result)))))))
