(ns pluggable.plugin-registry-test
  (:require [pluggable.core :as sut]
            #?(:clj [clojure.test :as t :refer [deftest testing is use-fixtures]]
               :cljs [cljs.test :as t :include-macros true :refer [deftest testing is use-fixtures]]))
  #?(:clj (:import [clojure.lang ExceptionInfo])))

;; Reset plugin registry between tests
(defn reset-registry [f]
  (reset! @#'pluggable.core/plugin-registry {})
  (f))

(use-fixtures :each reset-registry)

(deftest defplugin-tests
  (testing "Basic plugin definition"
    (sut/defplugin {:id :test-plugin})
    (is (= :test-plugin (:id plugin)))
    (is (= 1 (count (sut/registered-plugins)))))

  (testing "Plugin with extensions"
    (sut/defplugin {:id :ext-plugin
                    :extensions [{:key :test/ext
                                :handler (fn [db vals] db)
                                :doc "Test extension"}]})
    (is (= :ext-plugin (:id plugin)))
    (is (= 1 (count (:extensions plugin)))))

  (testing "Invalid plugin definition throws"
    (is (thrown? ExceptionInfo 
                 (sut/defplugin {:name "Invalid"})))))

(deftest registered-plugins-tests
  (testing "Empty registry"
    (is (empty? (sut/registered-plugins))))
  
  (testing "Multiple plugins"
    (sut/defplugin {:id :plugin1})
    (sut/defplugin {:id :plugin2})
    (let [plugins (sut/registered-plugins)]
      (is (= 2 (count plugins)))
      (is (= #{:plugin1 :plugin2} 
             (set (map :id plugins)))))))

(deftest describe-registered-plugins-tests
  (testing "Empty registry description"
    (is (= "# Registered Plugins\n\n" 
           (sut/describe-registered-plugins))))
  
  (testing "Plugin with extensions description"
    (sut/defplugin {:id :test-plugin
                    :extensions [{:key :test/ext
                                :doc "Test extension"}]})
    (let [desc (sut/describe-registered-plugins)]
      (is (string? desc))
      (is (.contains desc "test-plugin"))
      (is (.contains desc "Test extension")))))
